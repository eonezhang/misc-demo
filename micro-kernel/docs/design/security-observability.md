# 安全、可观测性与配置

- 状态：现行（对应 `0.1.0-SNAPSHOT`）
- 相关：[architecture.md](architecture.md)、[operations.md](../operations.md)

## 1. 安全链

`PluginSecurityConfiguration` 是唯一的 `SecurityFilterChain`：

```java
.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
.requestMatchers("/actuator/**").hasRole("PLATFORM_ADMIN")
.requestMatchers("/api/platform/plugins", "/api/platform/plugins/**").hasRole("PLATFORM_ADMIN")
.anyRequest().permitAll()
```

认证方式为 HTTP Basic，`SessionCreationPolicy.STATELESS`，CSRF 关闭。

### 1.1 为什么 CSRF 可以关闭

无状态会话 + HTTP Basic：浏览器不会自动附带凭证（不像 cookie），因此不存在经典 CSRF 前提。这也是 `STATELESS` 与 `csrf.disable()` 必须成对出现的原因——如果将来改成 cookie 会话，CSRF 必须重新开启。

### 1.2 anyRequest().permitAll() 的真实含义

这一行容易被误读为"所有端点公开"。实际情况：

| 路径 | 全局安全链 | 端点级判定 |
| --- | --- | --- |
| `/api/platform/plugins/**` | 要求 `ROLE_PLATFORM_ADMIN` | 无 |
| `/actuator/**`（除 health） | 要求 `ROLE_PLATFORM_ADMIN` | 无 |
| `/plugins/{id}/{ver}/assets/**` | 放行 | 无（资源本身按插件状态与版本判定） |
| `/api/plugins/{id}/**` | 放行 | `PluginRequestTracker` 执行 |
| `/api/platform/ui-manifest` | **放行** | 按 authorities 过滤结果 |
| 其他 | 放行 | 无 |

插件受保护端点要求非匿名认证并精确匹配 `plugin:{pluginId}:{permission}` authority，由 `PluginRequestTracker` 独立执行。全局 `permitAll` 只是把决策权交给端点级判定。

### 1.3 ui-manifest 的授权位置

`/api/platform/ui-manifest` **不在管理员白名单内**，任何请求都能到达控制器，由控制器按 authorities 过滤返回内容。匿名请求按空权限集合处理，只能看到 `requiredPermissions` 为空的条目。

这是设计选择而非遗漏：UI 清单是前端启动时需要的能力发现端点，若要求认证，前端在登录前无法渲染菜单结构。

## 2. 信任与隔离边界

**Spring 子上下文和独立 ClassLoader 提供的是组织与生命周期隔离，不是安全隔离。**

可信插件仍能：

| 能力 | 说明 |
| --- | --- |
| 访问父上下文 Bean | 包括 `DataSource`、审计日志、指标注册表 |
| 创建线程 | 事件线程、任务线程之外的自定义线程不受平台跟踪 |
| 分配内存 | 无配额 |
| 读写 JVM 可访问的文件 | 包括插件目录、配置、环境变量 |
| 修改共享状态 | 通过共享 Bean 影响其他插件或内核 |

如果未来引入第三方或不可信插件，正确做法是**独立进程/服务 + 系统级身份隔离 + 资源配额 + 受控 IPC**，而不是增加 ClassLoader 限制。ClassLoader 从来不是安全边界。

## 3. 审计

### 3.1 存储

`PluginAuditLog` 在构造时按 `DataSource` 是否存在决定存储方式：

| 条件 | 存储 | 容量 |
| --- | --- | --- |
| 有 `DataSource` | `platform.plugin_audit` 表（同时保留内存队列） | 表无上限，内存队列 1000 |
| 无 `DataSource` | 内存 `ConcurrentLinkedDeque` | 1000 条，超出丢弃最旧 |

平台迁移脚本 `db/platform-migration/V1__create_plugin_audit.sql` 建立 `platform` schema 与审计表。

### 3.2 记录内容

| 字段 | 说明 |
| --- | --- |
| `created_at` | 操作完成时间 |
| `actor` | 认证用户名称 |
| `operation` | `install` / `upgrade` / `start` / `stop` / `uninstall` |
| `plugin_id` | 插件 ID |
| `version` | 插件版本 |
| `outcome` | 结果描述 |

安装与升级成功时 `outcome` 包含 `sha256=<摘要>`。升级失败且涉及迁移时额外记录一条 `forward fix required`（见 [failure-recovery.md](failure-recovery.md#38-11-升级中迁移已提交)）。

### 3.3 缺口

- 只记录管理操作，**不记录**插件的业务行为（谁访问了哪个插件端点）。
- `actor` 直接取 `authentication.getName()`，没有操作来源 IP、请求 ID。
- 内存模式下审计随进程退出丢失。
- 没有持久化"插件期望状态"，重启后无法从审计表重建应该运行哪些插件。

## 4. 健康检查

`PluginHealthIndicator` 的判定极简：

```java
List<PluginInfo> failed = pluginRuntime.plugins().stream()
    .filter(plugin -> plugin.state().equals("FAILED")).toList();
if (!failed.isEmpty()) return Health.down().withDetail("failedPlugins", ...).build();
return Health.up().withDetail("loadedPlugins", pluginRuntime.plugins().size()).build();
```

### 4.1 语义问题

任一插件 `FAILED` → 整个 `plugins` 健康组件 `DOWN`。但按 [lifecycle-state-machine.md](lifecycle-state-machine.md)，`FAILED` 插件**可能仍在正常服务**（矩阵中 `FAILED + 可服务` 的行）。

这产生两种误判：

| 实际情况 | 健康检查报告 | 问题 |
| --- | --- | --- |
| `FAILED` 但已完整恢复，正常服务 | `DOWN` | 过度告警，可能导致编排系统误重启 |
| `FAILED` 且恢复不完整，请求全失败 | `DOWN` | 正确 |
| 某插件 `DISABLED`（管理员主动停） | `UP` | 正确（不算故障） |

当前行为是**刻意的保守**：健康组件反映生命周期故障，不假装故障从未发生。但如果生产编排依据此信号重启进程，会把一个仍在服务的插件连带拖垮。

### 4.2 演进方向

应先确认部署目标：

- **若"单插件故障 = 平台降级"**：改为 `Health.status(DEGRADED)` 或自定义状态，并把 `plugins` 组件移出 liveness/readiness 判定。
- **若"单插件故障 = 平台故障"**：保持现状。

两种选择都要求在 `PluginInfo` 或健康详情中暴露"是否仍在服务"，否则无法区分上表前两行。

## 5. 指标

### 5.1 已注册指标

| 指标 | 类型 | 标签 | 含义 |
| --- | --- | --- | --- |
| `platform.plugins.started` | Gauge | 无 | 当前 `STARTED` 状态的插件总数 |
| `platform.plugin.started` | Gauge | `plugin` | 单插件是否处于 `STARTED`（1/0） |
| `platform.plugin.lifecycle` | Counter | `operation`、`plugin`、`outcome` | 生命周期操作次数 |

`PluginMetrics.synchronizePluginGauges` 在每次 `record` 后同步单插件 Gauge：新插件注册、已消失插件从 `MeterRegistry` 移除。

### 5.2 基数风险

`platform.plugin.lifecycle` 的 `plugin` 标签是**插件 ID**，属于无界基数。插件频繁安装/卸载会在 Prometheus 中留下永久的时间序列。当前没有清理机制，也没有按插件数量设上限。

`platform.plugin.started` 会在插件消失时移除，但时间序列在 Prometheus 侧仍然存在。

生产环境应评估：是否需要把 `plugin` 标签改为有限的分类，或用 recording rule 聚合。

### 5.3 缺失的关键指标

| 缺失项 | 影响 |
| --- | --- |
| 排空耗时直方图 | 无法发现"停止越来越慢"的退化 |
| 在途请求数 / 在途扩展调用数 Gauge | 无法观察排空是否接近超时 |
| 加载/卸载次数 Counter | 无法判断热插拔频率与泄漏相关性 |
| Metaspace 使用量 | 类加载器泄漏的唯一可靠信号 |
| 失败原因分类 Counter | 只能从日志统计 |

Backlog P1「卸载卫生」明确要求补充加载/卸载次数、失败状态和 Metaspace 指标。

## 6. Actuator 端点

`GET /actuator/plugins` 返回 `PluginEndpointSnapshot`：

```java
record PluginEndpointSnapshot(int total, long started, long disabled, long failed, List<PluginInfo> plugins)
```

暴露状态计数与全部插件快照，需要 `ROLE_PLATFORM_ADMIN`（`/actuator/**` 规则）。

`PluginInfo` 内容为 `id`、`version`、`state`、`description`、`requires`。**不含**失败原因、归档路径、类加载器信息，因此不会泄露本地路径。

`GET /actuator/health` 及子路径公开，但 `management.endpoint.health.show-details=when-authorized`，未认证请求只得到 `UP`/`DOWN` 而不含 `failedPlugins` 明细。

## 7. 配置项

| 配置 | 默认值 | 作用范围 |
| --- | --- | --- |
| `platform.plugins.directory` | `plugins` | PF4J 插件目录 |
| `platform.plugins.drain-timeout` | `10s` | **仅** REST 请求排空，接受 Spring `Duration` 格式 |
| `spring.servlet.multipart.max-file-size` | `64MB` | 单上传文件限制 |
| `spring.servlet.multipart.max-request-size` | `65MB` | 单上传请求限制 |
| `management.endpoints.web.exposure.include` | `health,info,metrics,plugins` | 暴露的 Actuator 端点 |
| `management.endpoint.health.show-details` | `when-authorized` | 健康详情授权策略 |

### 7.1 drain-timeout 的传播范围

这是最容易误读的配置。`PluginContributionsConfiguration` 只在创建 `PluginRestContributionHandler` 时读取它：

```java
Duration drainTimeout = environment.getProperty("platform.plugins.drain-timeout", Duration.class, Duration.ofSeconds(10));
return new PluginRestContributionHandler(pluginHandlerMapping, requestTracker, drainTimeout);
```

**扩展租约、事件、任务三处的 10 秒是构造函数硬编码**：

| 组件 | 超时来源 |
| --- | --- |
| REST 排空 | `platform.plugins.drain-timeout` |
| 扩展租约 | `PluginRuntime` → `PlatformPluginManager` → `PluginInvocationTracker`，构造参数默认 10 秒；`PluginConfiguration` 未传入配置 |
| 事件 | `PlatformEventBus()` 无参构造，10 秒 |
| 任务 | `PluginJobScheduler()` 无参构造，10 秒 |

要统一配置，需要让 `PluginConfiguration` 读取同一个属性并传下去，同时为 `PlatformEventBus` / `PluginJobScheduler` 增加带参数的 Bean 定义。

### 7.2 上传限制的两处校验

`spring.servlet.multipart.max-file-size=64MB` 是 Servlet 层限制，`PluginManagementService.MAX_PLUGIN_BYTES` 是业务层限制（同样 64 MiB）。两处独立存在，修改时需同步，否则 Servlet 层放行但业务层拒绝（或反之，导致超限文件先落盘再被拒）。

## 8. 日志

当前没有统一的插件日志前缀约定。插件 ID 只出现在部分日志消息里：

```java
logger.error("Plugin '{}' failed while handling event {}", subscription.pluginId(), ...);
logger.info("Applied {} database migrations for plugin '{}' in schema '{}'", ...);
```

`PlatformEventBus`、`PluginJobScheduler`、`PluginMigrationContributionHandler` 的消息带 `pluginId`，但 `PluginSpringContexts`、`PluginContributionRegistry` 的关键失败路径不带——它们通过异常传递插件 ID，最终可能只在上层日志里出现。

Backlog P2 要求统一 MDC `pluginId`。这件事的收益在排查多插件同时故障时最明显：目前只能靠 grep 异常消息里的插件 ID 关联。

## 9. 待决策项

| 问题 | 现状 | 需要谁决定 |
| --- | --- | --- |
| 健康检查是否与宿主存活解耦 | 未解耦，`FAILED` → `DOWN` | 部署目标 |
| 审计是否记录业务访问 | 不记录 | 合规要求 |
| 指标基数上限 | 无限制 | 监控容量 |
| 日志 MDC 格式 | 不统一 | 运维工具链 |
| 插件归档签名 | 无验证 | 供应链安全要求 |