# 采用 Java 25 预览特性 StructuredTaskScope 封装有界结构化并发

Status: accepted（取代 [ADR-0012](0012-homepage-layout-as-site-scoped-aggregate.md) 中关于并发实现形状的决策）

随着 Java 25（JEP 505）进一步演化结构化并发与虚拟线程体系，先前在 `PublicHomepageAggregation` 与 `SearchSubmissionDispatcher` 中分别手写 `ExecutorService.invokeAll`、`newVirtualThreadPerTaskExecutor()` 与 `Future.get()` 循环的方式存在两方面不足：

1. 超时取消、部分结果隔离、并发信号量及中断恢复逻辑在各业务服务中重复实现；
2. 搜索引擎波次派发缺少早于租约期（`leaseDuration`）的整波截止时间与取消后置保护，一旦慢适配器阻塞，可能在租约即将到期被他节点接管前仍写入 outbox 状态。

## Considered Options

- **维持现有 `ExecutorService.invokeAll` + `Future` 手写模板**：被否，样板代码分散且与 Java 25 结构化并发规范脱节。
- **开启 `--enable-preview` 并将 `StructuredTaskScope` 严格收敛在 `common.concurrent.BoundedFanOut`**：采纳。将全部预览 API 依赖隔离在单一工具类中，业务服务仅面对稳定的 `Outcome`（`Succeeded` / `Failed` / `TimedOut`）封闭接口。

## Consequences

- **构建与运行参数统一**：`build.gradle.kts` 为 `compileJava`、`test`、`mediaHeapUploadTest` 与 `bootRun` 统一开启 `--enable-preview`；[运维手册](../operations.md) 明确要求生产环境 `java --enable-preview -jar ...` 启动。未来 JDK 正式定稿 `StructuredTaskScope` 时，只需移除该标志并局部调整 `BoundedFanOut` 即可。
- **预览 API 单点隔离**：禁止在 `BoundedFanOut` 之外直接导入或调用 `java.util.concurrent.StructuredTaskScope`。`BoundedFanOut` 使用 `Joiner.awaitAll()` + `Configuration.withTimeout(...)` + 命名虚拟线程工厂，单任务异常不会误杀同批兄弟任务，超时与父线程中断都会取消并等待所有子任务退出后再读取 `Subtask.state()`，并通过 `Semaphore` 在子任务内实现可中断的并发度上限（如首页聚合 8 个并发读库名额，防止打满 HikariCP 20 连接池）。
- **ThreadLocal 与事务边界纪律**：子任务运行在独立虚拟线程上，不自动继承 Spring 请求上下文、安全上下文或 `SiteContext` 等 `ThreadLocal`，调用方必须在扇出前提取所需不可变数据显式传入；且调用方绝不允许在持有 `@Transactional` 数据库连接时等待扇出完成。
- **搜索引擎派发增强**：`SearchSubmissionDispatcher` 改用 `BoundedFanOut` 执行波次派发，引入严格小于 `leaseDuration` 的波次截止时间，并在写入 outbox 前检查中断标志；`JdkHttpClientPort` 配置命名虚拟线程执行器并在 Bean 销毁时显式关闭 `HttpClient` 与执行器。
