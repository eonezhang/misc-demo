# 贡献子系统语义

- 状态：现行（对应 `0.1.0-SNAPSHOT`）
- 相关：[contribution-model.md](contribution-model.md)、[ADR-0007](../adr/0007-plugin-schema-by-sha256.md)、[ADR-0009](../adr/0009-deny-by-default-plugin-endpoints.md)

本文按子系统说明**确切行为**，不重复贡献协议本身。协议见 [contribution-model.md](contribution-model.md)。

## 1. 同步扩展调用

扩展是最直接的调用入口，不走贡献注册表，但受扩展租约保护。

### 1.1 契约

1. 在 `kernel-api` 中定义继承 `ExtensionPoint` 的接口。
2. 插件实现同时标注 `@Extension`（PF4J 发现）与 `@Component`（Spring 容器）。
3. PF4J 通过扩展索引发现实现类，`SpringExtensionFactory` 从插件上下文取 Bean。
4. 内核通过 `PluginRuntime.greetingExtensions()` 等入口查找扩展。
5. 调用必须经 `PluginRuntime.invokeExtension(extension, function)`。

### 1.2 invokeExtension 的确切行为

```java
public <T, R> R invokeExtension(T extension, Function<T, R> invocation) {
    PluginWrapper plugin = pluginManager.whichPlugin(extension.getClass());
    if (plugin == null) throw new IllegalArgumentException("Extension is not owned by a plugin");
    if (plugin.getPluginState() != PluginState.STARTED && !pluginManager.isServing(plugin.getPluginId())) {
        throw new IllegalStateException("Plugin is not serving extensions: " + plugin.getPluginId());
    }
    try (var ignored = pluginManager.invocations().acquire(plugin.getPluginId())) {
        Thread thread = Thread.currentThread();
        ClassLoader previousClassLoader = thread.getContextClassLoader();
        thread.setContextClassLoader(extension.getClass().getClassLoader());
        try {
            return invocation.apply(extension);
        } finally {
            thread.setContextClassLoader(previousClassLoader);
        }
    }
}
```

（`PluginRuntime.java:48-66`）

四个保证：

1. **所有权校验**：扩展类必须归属某个插件，否则拒绝。
2. **服务能力校验**：`STARTED` 或"服务中的 `FAILED`"，其余直接拒绝。
3. **租约**：`acquire` 在准入关闭时抛 `IllegalStateException("Plugin is not accepting extension invocations: ...")`，停止期间的调用快速失败。
4. **TCCL**：调用期间设置为扩展实现类的类加载器，`finally` 恢复。

### 1.3 排空

停止时 `PluginInvocationTracker.drain` 关闭准入并等待在途调用归零，**默认 10 秒**（`PlatformPluginManager` 构造函数硬编码 `Duration.ofSeconds(10)`，`PluginConfiguration` 未传入可配置值）。

超时后 `drain` 内部调用 `state.resume()` 重开准入再抛异常（`PluginInvocationTracker.java:36-42`），插件保持可服务。

### 1.4 已知边界

- 插件自行暴露内部 Bean、绕过 `invokeExtension` 的调用**不受排空保护**。这类调用在停止时会访问已关闭的上下文。
- 扩展没有独立的业务执行超时。一个永不返回的扩展会让停止一直等到 10 秒超时。
- 宿主侧 `GreetingController` 把 `IllegalStateException` 转成 `503`，但这是宿主约定，不是框架保证。

## 2. REST 端点

### 2.1 路由前缀

插件中带 `@Controller` / `@RestController` 的 Bean 由 `PluginRequestMappingHandlerMapping` 扫描，声明的映射统一加前缀：

```text
/api/plugins/{pluginId}/{插件原始路径}
```

例如 `@RequestMapping("/sample")` + `@GetMapping("/hello")` → `/api/plugins/sample-greeting/sample/hello`。

插件 ID 必须匹配 `[A-Za-z0-9][A-Za-z0-9_-]{0,63}`，否则注册阶段直接失败（`PluginRequestMappingHandlerMapping.java:27-29`）。

#### 路由不含版本段

上面的路径只有 `{pluginId}`，**没有** `{version}`。这与静态资源路径形成对比：

```text
REST  : /api/plugins/{pluginId}/...              ← 无版本
资产  : /plugins/{pluginId}/{version}/assets/... ← 有版本
```

静态资源带版本是因为响应了一年 `immutable` 缓存，URL 必须随版本变化才能避免旧缓存。REST 路径不带版本，是因为内核不支持多个版本并行（见 ADR-0010 与 2.2 非目标）。

这个取舍在升级时产生一个**语义落差**，运维上容易被忽略：

升级流程是「先停旧、再启新」（见 `docs/operations.md` 2.4）。在旧版本停止完成之后、新版本路由注册完成之前，该插件的所有 REST 路由**不存在**，客户端得到 `404`。也就是说：

- 升级期间的 `404` 不代表插件被删除，也不代表 URL 写错，而是「新旧版本之间的空窗」。
- 客户端如果按 `404` 做缓存或熔断决策（例如标记资源不存在），会在升级窗口内得出错误结论。
- 这个窗口的长度取决于新版本的启动耗时，包括迁移执行时间；迁移耗时长的插件窗口更明显。

因此调用方应当：

1. 把插件端点的 `404` 当作**可能瞬时**的信号处理，不要把 `404` 持久化为「资源已不存在」。
2. 若需要区分「空窗」与「真不存在」，只能依靠插件列表等带外信息，因为两者的 HTTP 响应不可区分。
3. 升级操作应在业务低峰执行，并预期出现短暂的 `404` 而非 `503`。

反过来，**同一版本内的**停止是可区分的：排空期间返回 `503` + `Retry-After`，排空完成才变 `404`（见 2.3 与 2.5）。所以「`503` 表示暂时不可用、`404` 表示确实不在」这条规则**只在单次停止内成立**；跨升级窗口时 `404` 也会是瞬时的。若未来要支持并行版本或灰度，就需要把版本段引入 REST 路径，并与静态资源的版本化策略统一。

### 2.2 访问策略强制

每个映射方法**必须且只能**声明一种访问策略：

| 注解 | 语义 |
| --- | --- |
| `@PublicEndpoint` | 公开端点，无认证要求 |
| `@RequiresPermission("code")` | 要求已认证用户持有 `plugin:{pluginId}:{code}` authority |

两者都缺、或两者都有，注册阶段抛 `IllegalStateException`：

```java
if (permissionProtected == publicEndpoint) {
    throw new IllegalStateException("Plugin endpoint must declare exactly one access policy: ...");
}
```

（`PluginRequestMappingHandlerMapping.java:46-49`）

这个检查在**注册阶段**执行，因此违规插件启动失败，不会出现"路由已注册但策略未定"的窗口。

`@RequiresPermission` 引用的权限还必须由该插件的 `PluginPermissionProvider` 声明，否则请求被拒（`PluginRequestTracker.authorizationFailure`）。

### 2.3 请求生命周期

```mermaid
sequenceDiagram
    participant C as Client
    participant S as Spring Security
    participant T as PluginRequestTracker
    participant H as Plugin Controller
    C->>S: HTTP 请求
    S->>T: 通过全局安全链
    T->>T: 校验访问策略与插件状态
    alt 权限不足或匿名访问受保护端点
        T-->>C: 403
    else 插件正在启动或排空
        T-->>C: 503 + Retry-After: 1
    else 允许执行
        T->>T: activeRequests + 1
        T->>H: 调用业务方法
        H-->>C: 响应
        T->>T: activeRequests - 1
    end
```

各分支的确切状态码：

| 条件 | 响应 |
| --- | --- |
| 无访问策略 / 权限未声明 / 未认证 / 缺 authority | `403`（不是 `401`） |
| 插件正在排空（`draining = true`） | `503` + `Retry-After: 1` |
| 映射已注销 | Spring MVC 默认 `404`（单次停止已完成，或处于升级窗口，见 2.1） |
| 请求中抛出 `IllegalStateException` | 取决于控制器，宿主示例转 `503` |

受保护端点在未认证时返回 `403` 而非 `401`，因为 `PluginRequestTracker` 只做 authorization 判定，不做 authentication challenge。

### 2.4 请求计数与异步

计数器只有一组 `activeRequests` / `draining`（`PluginRequestTracker.java:197-242`）。异步请求通过 `AsyncListener.onComplete` 完成计数，且靠请求属性 `REQUEST_COMPLETION` 保证同步/异步路径只扣减一次（`PluginRequestTracker.java:148-154`）。

`afterCompletion` 在 `request.isAsyncStarted()` 时直接返回，把扣减交给异步监听器。

### 2.5 排空与恢复

撤销 `revoke()` 只做两件事：

```java
requestTracker.beginDrain(pluginId);              // 拒绝新请求
requestTracker.awaitDrained(pluginId, drainTimeout); // 等待归零
```

映射注销推迟到 `completeRevoke()`。这样在排空期间路由仍在，返回 `503` 而不是 `404`——客户端能区分"暂时不可用"和"不存在"。

超时后 `revoke()` 抛异常，注册表恢复代次，`restore()` 重新 `activate` 跟踪器。插件继续服务，PF4J 状态为 `FAILED`。

`completeRevoke()` 中若 `finishDrain` 抛异常，会把已注销的映射**重新注册回去**，保证失败后路由不丢（`PluginRestContributionHandler.java` 的 `completeRevoke` 实现）。

排空超时可通过 `platform.plugins.drain-timeout` 配置，接受 Spring `Duration` 格式，默认 `10s`。

### 2.6 错误降级语义

插件端点抛出的异常由**宿主**的异常处理链处理，不由插件决定。这带来一组必须明确的规则（`PluginErrorSemanticsTest` 固化了全部四条）：

| 场景 | 结果 |
| --- | --- |
| 未处理异常 | Spring Boot 标准错误体，HTTP `500`；消息、异常类名、堆栈**均不出现在响应中** |
| 控制器内部 `@ExceptionHandler` | 正常生效，与普通 Spring MVC 一致 |
| 插件级 `@ControllerAdvice` | **不参与**，异常降级为通用 `500` 响应体 |
| `ResponseStatusException` | 保留状态码，**丢弃 reason** |

两条规则的成因：

- **advice 不生效**：`@ControllerAdvice` 只从宿主上下文发现。插件 Bean 在子上下文中，宿主的 `ExceptionHandlerExceptionResolver` 看不到它们。这是"插件不得声明 `@ControllerAdvice`"这条禁止事项的实际技术原因，而不是约定。
- **reason 被丢弃**：Spring Boot 默认的 `spring.web.error.include-message=never`（Spring Boot 4 起 `server.error.*` 已弃用，改为 `spring.web.error.*`）。即使插件抛出带 reason 的 `ResponseStatusException`，响应体也不会暴露它。

对插件开发的影响：**不要把面向客户端的错误信息放在异常 message 里**。需要定制错误体时，只能在控制器内部用 `@ExceptionHandler` 显式构造响应，并自行控制敏感信息。

## 3. 权限

### 3.1 代码格式

`[a-z][a-z0-9._-]{0,63}`，同一插件内不可重复（`PluginPermissionRegistry.java:15-28`）。

### 3.2 authority 格式

```text
plugin:{pluginId}:{permissionCode}
```

例如 `plugin:sample-greeting:greeting.read`。

### 3.3 职责边界

`PluginPermissionRegistry` 只保存**当前已启动插件声明的权限点**，不负责用户、角色或授权持久化。

停止插件会注销权限声明。既有用户的授权记录如何处理由宿主身份系统决定——如果用户 authorities 里仍有 `plugin:x:y` 而插件已停，该 authority 变成死值，不会造成越权（因为没有对应路由），但应在清理策略中处理。

### 3.4 停用后的行为

| 阶段 | `isDeclared` 结果 | 对请求的影响 |
| --- | --- | --- |
| 正常服务 | `true` | 按权限放行 |
| `revoke` 后（排空期间） | `false` | 新请求 `403`（策略校验先于排空判定） |
| 停止完成 | `false` | 路由不存在，`404` |

注意顺序：`authorizationFailure` 在 `tryAcquire` 之前执行（`PluginRequestTracker.java:67-80`），因此排空期间的受保护端点返回 `403` 而非 `503`。这是可接受的：两种状态都不提供服务。

## 4. 平台事件

### 4.1 契约

插件通过 Spring Bean 实现 `PlatformEventListener`：

```java
Class<? extends PlatformEvent> eventType();
void onEvent(PlatformEvent event);
```

### 4.2 分发语义

`PlatformEventBus.publish`（`PlatformEventBus.java:75-89`）：

| 场景 | 行为 |
| --- | --- |
| 无活动事务同步 | 立即安排异步分发 |
| 有事务同步 | 仅在 `afterCommit` 后分发 |
| 事务回滚 | 不投递 |

匹配规则是 `eventType.isInstance(event)`，即**允许接收子类型**。

每次投递使用独立虚拟线程，TCCL 设为监听器实现类的类加载器。监听器异常只记日志，不影响其他监听器：

```java
try {
    subscription.listener().onEvent(event);
} catch (RuntimeException exception) {
    logger.error("Plugin '{}' failed while handling event {}", ...);
}
```

### 4.3 明确不提供的保证

- 不持久化，进程重启丢失。
- 不重试，无死信队列。
- 无全局顺序，每个监听器独立线程。
- 无跨节点投递。

**因此事件适用于进程内异步通知，不可当作可靠消息队列**。需要至少一次投递或审计级可靠性时应引入 Outbox 或持久化事件表。

### 4.4 撤销

`pause(timeout)`：

1. `active = false` 拒绝新投递。
2. 中断所有运行线程（每个线程只中断一次，记录在 `interruptedThreads`）。
3. 等待 `activeCalls` 归零，默认 10 秒。

超时抛异常，`revoke()` 失败，注册表恢复代次，`resume()` 重新接收事件。

`close()` 只在暂停和排空全部成功后调用，从总线的订阅列表移除并清理空列表。

## 5. 定时任务

### 5.1 契约

```java
String id();
Duration interval();
void execute();
```

任务 ID 在插件内唯一，`interval` 至少 1 毫秒（`PluginJobScheduler.java:46-48`）。

### 5.2 调度行为

| 项 | 行为 |
| --- | --- |
| 计时器 | 单线程 `ScheduledThreadPoolExecutor`，daemon，命名 `plugin-job-timer` |
| 首次延迟 | `0` |
| 后续调度 | `scheduleWithFixedDelay`（上次结束后再计间隔） |
| 实际执行 | 独立虚拟线程，名称 `plugin-job-{pluginId}-{jobId}` |
| 并发 | 同一任务前一次未结束时本次触发被**跳过**，不重入 |
| 异常 | 记录日志，不终止后续调度 |

### 5.3 撤销

`pause(timeout)`：设 `paused = true`、取消 future（`cancel(false)`，不中断正在跑的 timer 线程）、中断运行中的虚拟线程、等待完成，默认 10 秒。

超时抛异常，`resume()` 重新调度原任务——**不重复注册，不丢失任务 ID**。

`close()` 只在排空成功后移除注册。

### 5.4 单节点限制

没有分布式锁或调度所有权。多实例部署时**每个节点各自执行同一任务**。集群化前必须先解决任务所有权与去重，不能仅把应用水平扩容。

## 6. 数据库迁移

### 6.1 契约

```java
Collection<String> locations();
```

位置必须以 `classpath:` 开头且不含 `..`（`PluginMigrationContributionHandler.java:40-44`）。

### 6.2 schema 命名

```text
plg_ + SHA-256(pluginId UTF-8) 的前 20 字节十六进制
```

即 `plg_` 加 40 位十六进制字符。规则目的是避免直接用插件 ID 带来的三类冲突：

| 问题 | 直接用 ID 的后果 | 哈希后 |
| --- | --- | --- |
| 大小写 | Postgres 折叠标识符，`Orders` 与 `orders` 冲突 | 不同哈希 |
| 特殊字符 | 需转义，易注入 | 全十六进制 |
| 标识符长度 | Postgres 截断到 63 字节，长 ID 冲突 | 固定 43 字符 |

`kernel-core` 测试中包含 `migration-test/orders-api` 与 `migration-test/orders_api` 两个目录，正是为了证明这两个 ID 映射到不同 schema。

### 6.3 执行

```java
Flyway.configure(pluginContext.getClassLoader())
    .dataSource(dataSource)
    .schemas(schema)
    .defaultSchema(schema)
    .table("flyway_schema_history")
    .locations(locations.toArray(String[]::new))
    .load()
    .migrate();
```

要点：

- 用插件类加载器读取迁移脚本，确保插件归档内的 SQL 被找到。
- `flyway_schema_history` 位于插件自己的 schema。
- 无 `PluginMigrationProvider` 时返回空贡献，不要求 `DataSource`。
- 声明了迁移但没有 `DataSource` 时抛 `IllegalStateException`。

### 6.4 失败分类

```java
try {
    migrationsExecuted = flyway.migrate().migrationsExecuted;
} catch (RuntimeException exception) {
    throw new PluginMigrationCommittedException(pluginId, exception);
}
```

**进入 Flyway 执行阶段的任何异常都被归类为"已提交或提交状态未知"**。这是保守策略：宁可要求人工前向修复，不接受"可能已经改了库"的自动降级。

### 6.5 数据所有权

插件通过 `platform.plugin.schema` 获取 schema 名，可注入共享 `DataSource` 与 `JdbcClient`：

```java
GreetingDataStore(JdbcClient jdbcClient, @Value("${platform.plugin.schema}") String schema) {
    this.jdbcClient = jdbcClient;
    this.schema = schema;
}
```

共享连接**不代表共享表命名空间**。插件不应读写其他插件的 schema——当前没有技术强制手段，仅靠约定与代码评审。

### 6.6 数据生命周期

- `revoke()` 与 `completeRevoke()` 均不操作数据库。
- 普通卸载只移除代码，不删除 schema。
- 当前没有显式的数据清除 API，`hasCommittedChanges()` 恒为 `true` 表示"这段代码的迁移历史不可回退"。

## 7. UI 清单与静态资源

### 7.1 清单契约

```java
String route();                          // 宿主前端路由
String label();                          // 展示名称
String entryAsset();                     // 入口资源 URL
Set<String> requiredPermissions();       // 所需权限
```

`entryAsset` 必须以 `/plugins/{pluginId}/` 开头并包含 `/assets/`，`requiredPermissions` 必须全部由本插件声明。

### 7.2 清单端点

`GET /api/platform/ui-manifest` 按当前用户 authorities 过滤，只有满足条目全部权限时返回：

```java
.filter(entry -> entry.requiredPermissions().stream()
    .allMatch(code -> authorities.contains(PluginPermissionRegistry.authority(entry.pluginId(), code))))
```

（`PluginUiRegistry.java:27-31`）

匿名请求按空权限集合处理，因此只能看到 `requiredPermissions` 为空的条目。

### 7.3 静态资源

```text
/plugins/{pluginId}/{version}/assets/{assetPath}
```

读取条件（`PluginRuntime.java:152-182`）：

1. 路径非空、不含反斜杠、不以 `/` 开头。
2. 规范化后非绝对路径，无 `.` 或 `..` 段。
3. 插件状态为 `STARTED`，或是可服务的 `FAILED`。
4. URL 中的 `version` 与描述符版本**完全一致**。
5. 从插件类加载器的 `assets/` 下读取资源。

响应按扩展名推断 Content-Type，失败时用 `application/octet-stream`。缓存策略：

```java
CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable()
```

一年公开缓存 + `immutable` 意味着**资源 URL 必须随版本变化**，否则客户端永不重新拉取。

### 7.4 已知缺口

- 清单没有独立的 schema 版本字段，前端无法协商契约版本。
- 没有全局前端路由冲突解决策略。两个插件声明 `/greetings` 时，清单会返回两条，由前端自行处理（或产生冲突）。
- 权限过滤只按 authorities 判定，不区分"用户从未登录"与"登录但缺权限"，两者都得到空列表或过滤后列表。

## 8. 子系统对照速查

| 子系统 | order | 撤销时等待在途 | 超时可配置 | 恢复能力 |
| --- | ---: | --- | --- | --- |
| 迁移 | 10 | 不适用 | — | 不可恢复（无动作） |
| 权限 | 50 | 不适用 | — | 完整 |
| 事件 | 100 | 是（10 秒） | 否 | 完整（`resume`） |
| 任务 | 200 | 是（10 秒） | 否 | 完整（重新调度） |
| UI | 250 | 不适用 | — | 完整 |
| REST | 300 | 是（`drain-timeout`） | 是 | 完整（含重注册映射） |
| 扩展 | 不适用 | 是（10 秒） | 否 | 完整（`resume`） |

"超时可配置"只有 REST 一项为是。"恢复能力"指 `restore()` 能否让贡献重新服务，迁移因为无动作而天然"可恢复"，但其数据变更不可逆。