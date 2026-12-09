# 运维手册

- 面向：部署、值守、故障处理的人
- 相关：[failure-recovery.md](design/failure-recovery.md)、[lifecycle-state-machine.md](design/lifecycle-state-machine.md)、[security-observability.md](design/security-observability.md)

## 1. 运行形态

单节点、单 JVM。**不要水平扩容**——多实例会导致任务重复执行、迁移并发、启停状态不一致，详见 [ADR-0010](adr/0010-single-node-first.md)。

### 1.1 目录布局

```text
application.jar
plugins/
├── sample-greeting-0.1.0-SNAPSHOT.jar
├── .staging/     # 上传暂存，不是可加载来源
└── .backups/     # 升级期间的旧版本备份，不是可加载来源
```

`.staging` 和 `.backups` 不得手工当作插件来源。PF4J 只扫描 `plugins/` 下的 JAR。

### 1.2 配置

| 配置 | 默认 | 说明 |
| --- | --- | --- |
| `platform.plugins.directory` | `plugins` | 插件目录，相对工作目录 |
| `platform.plugins.drain-timeout` | `10s` | **仅** REST 排空超时 |
| `spring.servlet.multipart.max-file-size` | `64MB` | 上传单文件上限 |
| `spring.servlet.multipart.max-request-size` | `65MB` | 上传请求上限 |
| `management.endpoints.web.exposure.include` | `health,info,metrics,plugins` | Actuator 端点 |

**注意**：扩展调用、事件监听、定时任务三处的停止等待时间硬编码为 10 秒，`drain-timeout` 对它们无效。

### 1.3 数据库

需要 `DataSource` 时，宿主会在启动阶段执行 `db/platform-migration/V1__create_plugin_audit.sql`，建立 `platform` schema 与 `platform.plugin_audit` 表。

每个插件有独立 schema，名为 `plg_` + 40 位十六进制（SHA-256 前 20 字节）。

**schema 名无法从插件 ID 直接看出**。需要映射时自行计算：

```bash
printf '%s' 'sample-greeting' | sha256sum | cut -c1-40
# 结果加前缀 plg_
```

## 2. 日常操作

所有管理 API 需要 `ROLE_PLATFORM_ADMIN`（HTTP Basic）。

```bash
ADMIN="-u admin:password"
BASE=http://localhost:8080/api/platform/plugins
```

### 2.1 查看插件

```bash
curl $ADMIN $BASE
curl $ADMIN $BASE/audit?limit=50
curl $ADMIN http://localhost:8080/actuator/plugins
```

### 2.2 安装

```bash
curl $ADMIN -X POST -F "archive=@my-plugin-1.0.0.jar" $BASE
```

成功返回 `201`。失败：

| 状态码 | 原因 |
| --- | --- |
| `400` | 归档非法、超限、Manifest 缺字段、ID/版本格式错误 |
| `409` | 插件 ID 已存在，或同一归档已存在 |

安装包含启动。启动失败时归档可能已就位，插件处于 `FAILED`。

### 2.3 启动 / 停止

```bash
curl $ADMIN -X POST $BASE/my-plugin/start
curl $ADMIN -X POST $BASE/my-plugin/stop
```

停止成功 → `DISABLED`。停止失败 → `FAILED`，**但可能仍在服务**。

### 2.4 升级

```bash
curl $ADMIN -X POST -F "archive=@my-plugin-2.0.0.jar" $BASE/my-plugin/upgrade
```

流程：暂存校验 → 停止并卸载旧版本 → 旧归档移入 `.backups` → 新归档就位 → 加载启动 → 成功后删除备份。

**升级窗口内该插件的 REST 路由会短暂 `404`。** 因为 REST 路径不含版本段（`/api/plugins/{pluginId}/...`），旧版本停止后到新版本注册完成前，路由根本不存在，客户端得到的是 `404`，不是 `503`。这是设计取舍，不是故障；详见 [`docs/design/runtime-contributions.md`](design/runtime-contributions.md) 的「路由不含版本段」。

对运维的含义：

- 不要因为升级期间的 `404` 判定插件被删除或安装失败，看审计日志确认结果。
- 升级窗口长度主要取决于新版本启动耗时（含迁移执行）；迁移重的插件窗口更明显。
- 把升级安排在业务低峰；依赖该插件的调用方不应把 `404` 持久化为「资源已不存在」。

### 2.5 卸载

```bash
curl $ADMIN -X DELETE $BASE/my-plugin
```

成功返回 `204`。**不删除插件数据库 schema**。

失败 `409` 的常见原因：
- 插件处于 `FAILED` 且需要重试停止。
- 撤销未完成。

此时先 `stop`，成功后再 `DELETE`。

## 3. 故障处理

### 3.1 判断插件是否真的在服务

**不要只看 PF4J 状态**。`FAILED` 可能仍在正常服务（见 [ADR-0006](adr/0006-failed-is-not-unserviceable.md)）。

当前管理 API 不暴露"是否在服务"字段。可用以下间接判断：

```bash
# 1. 直接试探一个已知端点
curl -s -o /dev/null -w '%{http_code}\n' \
  -u user:pass http://localhost:8080/api/plugins/my-plugin/some/endpoint
# 200 → 在服务；503 → 排空中；404 → 路由已注销

# 2. 查日志是否有扩展调用拒绝
# "Plugin is not accepting extension invocations: my-plugin"
```

| 结果 | 含义 |
| --- | --- |
| `200` | 在服务 |
| `503` + `Retry-After: 1` | 正在排空（停止进行中） |
| `503` 持续 | 插件不可服务，扩展准入关闭 |
| `404` | 路由已注销，插件未运行；或正处于升级窗口（新旧版本之间） |
| `403` | 权限不足（可能是排空期间权限已注销） |

### 3.2 停止超时

**症状**：`POST /stop` 返回 `409`，插件状态 `FAILED`，但端点仍返回 `200`。

**原因**：某个请求、任务或事件监听器超过排空窗口未退出。

**处置**：

```bash
# 1. 确认是否真在服务（见 3.1）
# 2. 定位卡住的工作
#    - 日志搜索 "Timed out waiting for requests to drain for plugin"
#    - 日志搜索 "Timed out waiting for plugin event listener to finish"
#    - 日志搜索 "Timed out waiting for extension"
# 3. 修复根因（通常是某个请求/任务没有超时控制）
# 4. 重试停止
curl $ADMIN -X POST $BASE/my-plugin/stop
```

重试会跳过已成功撤销的贡献，**不会重新执行迁移**。如果根因是"某个任务永不返回"，重试仍会失败——此时需要重启进程。

### 3.3 插件卡在 FAILED 无法卸载

**症状**：`DELETE` 返回 `409`，消息含 `Unable to uninstall`。

**原因**：插件 `FAILED` 且保留失败状态（`retainsFailedPlugin` 为真），平台拒绝卸载以免上下文和句柄悬空。

**处置**：

```bash
# 必须先成功停止
curl $ADMIN -X POST $BASE/my-plugin/stop

# 停止成功（状态变 DISABLED 或 STOPPED）后再卸载
curl $ADMIN -X DELETE $BASE/my-plugin
```

若停止反复失败，说明有贡献的撤销/恢复逻辑存在缺陷，需要代码修复并重启进程。

### 3.4 升级失败后的状态判断

**看审计日志**：

```bash
curl $ADMIN "$BASE/audit?limit=20" | grep -i upgrade
```

| 审计内容 | 含义 | 动作 |
| --- | --- | --- |
| `success; sha256=...` | 升级成功 | 无 |
| `failed: <异常类名>` + 旧版本恢复 | 自动回滚成功 | 检查失败原因，修复后重试升级 |
| `forward fix required` | 迁移已提交 | **不自动回滚**，见 3.5 |
| `rollback aborted; new version remains loaded/failed` | 回滚中止 | 见 3.6 |

### 3.5 forward fix required

**这是最需要人工介入的情况。**

**症状**：升级接口返回错误，消息含 `forward fix required` 或 `migration committed`。

**系统状态**：

- 新版本归档在 `plugins/` 下。
- 旧版本归档在 `.backups/` 下。
- 插件状态 `FAILED`。
- 数据库已前进到新结构。

**为什么不自动回滚**：旧代码面对新结构可能静默产生不一致数据，比停机更危险。详见 [ADR-0008](adr/0008-forward-only-migration.md)。

**处置**：

1. 查看新版本启动失败的根因（日志）。
2. 修复代码，发布更高的版本号。
3. 用升级接口安装修复版本。
4. 若无法修复，只能按经过验证的数据库恢复流程处理（这是灾难恢复，不是常规操作）。

**不要**手工把 `.backups` 里的旧 JAR 复制回 `plugins/` 并启动——这正是设计要阻止的。

### 3.6 rollback aborted

**症状**：消息含 `rollback aborted; new version remains loaded/failed`。

**原因**：回滚前的前置检查失败——新版本未被完全卸载，或插件仍在注册表中。

**系统状态**：新旧归档并存，插件 `FAILED`。

**处置**：

```bash
# 1. 尝试停止（会走重试路径）
curl $ADMIN -X POST $BASE/my-plugin/stop

# 2. 停止成功后卸载
curl $ADMIN -X DELETE $BASE/my-plugin

# 3. 确认新归档已被删除；旧备份保留在 .backups
ls -la plugins/ .backups/

# 4. 重新安装旧版本（若需要）
curl $ADMIN -X POST -F "archive=@.backups/my-plugin-1.0.0-xxx.jar" $BASE
```

不需要"重建成升级事务"——升级是文件操作组合，没有事务表。

### 3.7 健康检查一直 DOWN

**症状**：`/actuator/health` 的 `plugins` 组件 `DOWN`，但业务看起来正常。

**原因**：任一插件为 `FAILED` 即 `DOWN`，**即使该插件仍在正常服务**。

**处置**：

1. 确认失败插件是否影响业务（按 3.1 探测）。
2. 若无影响，这是一次"已恢复但仍标记失败"的情况，按 3.2 重试停止。
3. 若 `DOWN` 会触发编排系统重启，应立即调整编排配置，不要依赖此信号做存活判定。

这是已知设计限制，见 [ADR-0006](adr/0006-failed-is-not-unserviceable.md#当前状态的准确表述)。

### 3.8 类加载冲突

**症状**：插件启动或首次调用时 `ClassCastException`、`LinkageError`、`NoSuchMethodError`，且两个类名完全相同。

**原因**：插件归档包含了平台类副本（Spring、PF4J、`kernel-api`）或私有依赖传递引入了这些包。

**处置**：

```bash
# 检查归档内容
unzip -l my-plugin-1.0.0.jar | grep -E 'org/springframework|org/pf4j|dev/microkernel/api|jakarta/|com/fasterxml'
```

当前构建检查只覆盖前三个前缀。若发现 `jakarta/`、`org/slf4j/`、`com/fasterxml/`，需要修改插件依赖声明（改为 `compileOnly` 或排除传递依赖）。

## 4. 监控

### 4.1 指标

| 指标 | 用途 |
| --- | --- |
| `platform.plugins.started` | 当前 `STARTED` 插件总数 |
| `platform.plugin.started{plugin}` | 单插件是否 `STARTED`（1/0） |
| `platform.plugin.lifecycle{operation,plugin,outcome}` | 生命周期操作计数 |

**建议告警**：

| 条件 | 含义 |
| --- | --- |
| `platform.plugins.started` 下降 | 有插件停止或失败 |
| `platform.plugin.lifecycle{outcome="failure"}` 增长 | 生命周期操作开始失败 |

**注意**：`plugin` 标签是无界基数，插件频繁装卸会在监控系统留下永久时间序列。

### 4.2 缺失的观测能力

以下指标当前**不存在**，需要靠日志或人工检查：

| 缺失 | 影响 |
| --- | --- |
| 排空耗时 | 无法发现"停止越来越慢" |
| 在途请求数 | 无法预判排空是否接近超时 |
| 加载/卸载次数 | 无法关联类加载器泄漏 |
| Metaspace 使用 | 泄漏的唯一可靠信号 |
| 失败原因分类 | 只能从日志统计 |

排查泄漏时手工检查：

```bash
jcmd <pid> VM.metaspace summary
jcmd <pid> GC.class_histogram | grep PluginClassLoader
```

多轮安装/卸载后 `PluginClassLoader` 实例数持续增长即为泄漏。

### 4.3 日志

日志中没有统一的 `pluginId` 前缀。当前只有部分组件带插件 ID：

| 组件 | 是否带 |
| --- | --- |
| `PlatformEventBus` | 是 |
| `PluginJobScheduler` | 是 |
| `PluginMigrationContributionHandler` | 是 |
| `PluginSpringContexts` | 否（靠异常传递） |
| `PluginContributionRegistry` | 否 |

多插件同时出问题时，只能靠异常消息里的插件 ID 做关联。

关键日志模式：

```text
Plugin endpoint must declare exactly one access policy: <Class>#<method>
Timed out waiting for requests to drain for plugin <id>
Timed out waiting for plugin event listener to finish: <id>
Plugin is not accepting extension invocations: <id>
Applied N database migrations for plugin '<id>' in schema '<schema>'
Plugin '<id>' failed while handling event <EventClass>
```

## 5. 停机与重启

### 5.1 正常停机

应用关闭时 `PluginRuntime.close()` 依次 `stopPlugins()` 和 `unloadPlugins()`。每个插件走完整三阶段停止。

**停机时间可能较长**：每个插件最坏 20 秒（贡献排空 10 秒 + 扩展排空 10 秒），插件越多越久。编排系统的 `terminationGracePeriodSeconds` 需要按插件数量设置。

建议值：`插件数 × 25 秒 + 10 秒缓冲`。

### 5.2 重启后的状态

**期望状态未持久化**。重启后 PF4J 按插件目录内容加载并启动所有插件，不参考停机前的启停状态。

| 停机前 | 重启后 |
| --- | --- |
| `STARTED` | 重新启动 |
| `DISABLED` | **也会被启动** |
| `FAILED` | 尝试启动，可能再次失败 |

要真正禁用一个插件，必须从 `plugins/` 目录移除归档（或卸载），不能只靠停止。

这是 Backlog P1「期望状态持久化」要解决的问题。

### 5.3 残留目录清理

| 目录 | 何时产生残留 | 清理 |
| --- | --- | --- |
| `.staging` | 上传中断、进程崩溃 | 可安全删除（不在服务中） |
| `.backups` | 升级中止、回滚失败 | **不要删**，是人工恢复的唯一副本 |
| `plugins/*.jar` | 升级中止后新旧并存 | 按 3.6 流程处理，不要手工删 |

当前没有自动清理机制。进程异常退出后需要人工检查。

## 6. 升级内核版本

1. 确认所有插件满足新内核的 `Plugin-Requires` 约束。
2. 备份 `plugins/` 目录与数据库。
3. 停止应用（等待完整停机）。
4. 替换 `application.jar`。
5. 启动，观察每个插件的加载日志。
6. 验证：插件列表、健康检查、各插件关键端点。

**PF4J 升级是契约变更**：`kernel-api` 直接暴露 PF4J 类型，PF4J 大版本升级需重新编译所有插件。

## 7. 应急检查清单

```text
[ ] 所有插件状态是什么？（GET /api/platform/plugins）
[ ] 有 FAILED 吗？它们还在服务吗？（探测端点）
[ ] 最近的管理操作为什么失败？（GET /audit）
[ ] 有 forward fix required 吗？（这是最高优先级）
[ ] 健康检查 DOWN 是否可忽略？（对照实际业务）
[ ] 日志里有超时消息吗？（定位卡住的工作）
[ ] 重启后插件是否都回来了？（期望状态未持久化，DISABLED 也会启动）
[ ] 有多实例吗？（有则立即回退到单实例）
```