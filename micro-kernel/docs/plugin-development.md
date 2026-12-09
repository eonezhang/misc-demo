# 插件开发者指南

- 面向：编写业务插件的人
- 相关：[runtime-contributions.md](design/runtime-contributions.md)、[ADR-0003](adr/0003-kernel-first-classloading-compileOnly.md)、[ADR-0009](adr/0009-deny-by-default-plugin-endpoints.md)

## 1. 插件工程骨架

### 1.1 最小 build.gradle.kts

```kotlin
plugins {
    id("dev.microkernel.plugin")
}

microKernelPlugin {
    id = "my-feature"                                                    // 必填，1-64 字符
    provider = "My Team"
    pluginClass = "dev.example.myfeature.MyFeaturePlugin"                // 必须全限定名
    requires = ">=0.1.0"                                                 // 内核版本约束
}

dependencies {
    compileOnly("org.springframework:spring-context")
    compileOnly("org.springframework:spring-jdbc")   // 需要数据库时
    compileOnly("org.springframework:spring-tx")     // 需要事务时

    implementation("com.example:some-private-lib:1.0") // 只有私有依赖用 implementation
}
```

convention plugin `dev.microkernel.plugin` 会自动：

- 应用 `java-library`，设 Java 25 toolchain。
- 添加 `kernel-api` 与 Spring Boot BOM 为 `compileOnly`。
- 添加 PF4J 为 `annotationProcessor`（生成扩展索引）。
- 写入 Manifest 的 `Plugin-Id` / `Plugin-Version` / `Plugin-Provider` / `Plugin-Class` / `Plugin-Requires`。
- 构建后检查归档不含 `org/springframework/`、`org/pf4j/`、`dev/microkernel/api/` 下的类。

### 1.2 依赖声明规则

| 依赖类型 | 声明方式 | 原因 |
| --- | --- | --- |
| `kernel-api` | 自动 `compileOnly` | 由宿主提供，重复打包导致类型冲突 |
| Spring 模块 | `compileOnly` | 同上 |
| PF4J | 自动 `annotationProcessor` | 只用于生成扩展索引 |
| 私有第三方库 | `implementation` | 随插件分发，宿主没有 |
| Jakarta / 日志 / Jackson | **不要声明** | 由宿主提供；当前构建检查未覆盖，但运行期必须唯一 |

**不要用 `implementation` 声明任何 Spring 或 PF4J 模块**。这会让归档包含平台类的副本，运行期产生 `ClassCastException`。

### 1.3 入口类

```java
package dev.example.myfeature;

import dev.microkernel.api.PlatformPlugin;
import org.pf4j.PluginWrapper;

public final class MyFeaturePlugin extends PlatformPlugin {
    public MyFeaturePlugin(PluginWrapper pluginWrapper) {
        super(pluginWrapper);
    }
}
```

继承 `PlatformPlugin` 后不需要覆写 `start()` / `stop()`——它们被 `final` 固定为委托给平台生命周期。**不要试图在这里自己创建 Spring 容器**。

### 1.4 包结构约定

平台从入口类所在包开始组件扫描（`context.scan(entryClass.getPackageName())`）。因此：

- 所有需要注册的 Bean 必须在入口类包或其子包下。
- 入口类应放在包的根位置，不要放在 `internal` 之类子包。

推荐的包结构：

```text
dev/example/myfeature/
├── MyFeaturePlugin.java          # 入口，放在包根
├── web/                          # @RestController
├── domain/                       # 业务服务
├── job/                          # PluginJob 实现
├── event/                        # PlatformEventListener 实现
├── ui/                           # PluginUiContribution 实现
├── permission/                   # PluginPermissionProvider 实现
└── persistence/                  # 数据访问
```

## 2. 六类贡献

### 2.1 REST 端点

```java
@RestController
@RequestMapping("/orders")
final class OrderController {
    @GetMapping("/{id}")
    @RequiresPermission("orders.read")
    OrderView get(@PathVariable String id) { ... }

    @GetMapping("/health")
    @PublicEndpoint
    String health() { return "ok"; }
}
```

最终路径为 `/api/plugins/{pluginId}/orders/{id}`。

**硬性要求**：每个映射方法必须且只能有一个 `@PublicEndpoint` 或 `@RequiresPermission`。缺失或冲突会导致插件启动失败，错误消息指明 `Class#method`。

#### 两条容易踩的端点陷阱

**错误体由宿主决定，不由插件决定。** 未捕获异常一律变成 Spring Boot 标准错误体 + `500`，且默认不包含 message、异常类名和堆栈。插件级 `@ControllerAdvice` 不生效（见 3. 禁止事项）。需要特定状态码或错误结构时，只能在**控制器内部**用 `@ExceptionHandler` 显式构造：

```java
@ExceptionHandler(OrderNotFoundException.class)
ResponseEntity<ProblemView> onNotFound(OrderNotFoundException ex) {
    return ResponseEntity.status(404).body(new ProblemView("order_not_found"));
}
```

不要把面向客户端的错误信息放在异常 message 里——即使抛 `ResponseStatusException` 带 reason，reason 也会被丢弃。详细规则见 [`docs/design/runtime-contributions.md`](design/runtime-contributions.md) 的「2.6 错误降级语义」。

**升级期间自己会 404。** 路径 `{pluginId}` 后**没有**版本段。升级是「先停旧、再启新」，中间窗口内该插件所有 REST 路由不存在，调用方得到 `404`。这是设计取舍而非缺陷；若你的插件有客户端在自己升级窗口内不能容忍 `404` 的可能，需要和客户端约定重试。详见 [`runtime-contributions.md`](design/runtime-contributions.md) 的「路由不含版本段」。

### 2.2 权限声明

```java
@Component
final class OrdersPermissionProvider implements PluginPermissionProvider {
    @Override
    public Collection<PluginPermission> permissions() {
        return List.of(
            new PluginPermission("orders.read", "Read orders"),
            new PluginPermission("orders.write", "Create and modify orders")
        );
    }
}
```

权限代码格式：`[a-z][a-z0-9._-]{0,63}`，插件内唯一。

用户需要持有的 authority 是 `plugin:{pluginId}:{code}`，例如 `plugin:orders:orders.read`。

**`@RequiresPermission` 引用的权限必须在这里声明**，否则请求一律被拒（`Undeclared endpoint permission`）。

### 2.3 同步扩展

```java
// kernel-api 中定义（由平台方维护）
public interface PricingExtension extends ExtensionPoint {
    BigDecimal price(String sku);
}

// 插件中实现，两个注解都需要
@Extension
@Component
public final class DefaultPricingExtension implements PricingExtension {
    @Override
    public BigDecimal price(String sku) { ... }
}
```

`@Extension` 让 PF4J 发现，`@Component` 让 Spring 提供实例。`SpringExtensionFactory` 从插件上下文取 Bean。

**调用方必须经 `PluginRuntime.invokeExtension`**，否则不受排空保护。

### 2.4 平台事件

```java
@Component
final class OrderEventListener implements PlatformEventListener {
    @Override
    public Class<? extends PlatformEvent> eventType() { return OrderCreated.class; }

    @Override
    public void onEvent(PlatformEvent event) { ... }
}
```

注意语义：

| 特性 | 是否支持 |
| --- | --- |
| 事务提交后投递 | 支持（有活动事务同步时） |
| 子类型匹配 | 支持（`isInstance`） |
| 至少一次投递 | **不支持** |
| 重试 / 死信 | **不支持** |
| 顺序保证 | **不支持** |
| 跨节点投递 | **不支持** |

监听器异常只记日志，不影响其他监听器，也不会重试。**不要用它做关键业务通知**，需要可靠性时应在业务代码里写 Outbox 表。

### 2.5 定时任务

```java
@Component
final class OrderCleanupJob implements PluginJob {
    @Override
    public String id() { return "order-cleanup"; }         // 插件内唯一

    @Override
    public Duration interval() { return Duration.ofMinutes(5); }  // 至少 1 毫秒

    @Override
    public void execute() { ... }
}
```

语义：

- 首次延迟 0，之后 fixed delay（上次结束后再计时）。
- 前一次未结束时本次跳过，**不并发重入**。
- 异常记录日志，不终止后续调度。
- 停止时中断运行线程并等待，超时后恢复调度。
- **单节点执行**。多实例会每节点各跑一次。

### 2.6 数据库迁移

```java
@Component
final class OrdersMigrationProvider implements PluginMigrationProvider {
    @Override
    public Collection<String> locations() { return List.of("classpath:db/migration"); }
}
```

迁移脚本放在 `src/main/resources/db/migration/`，命名遵循 Flyway 约定 `V1__create_orders.sql`。

数据访问：

```java
@Component
final class OrderRepository {
    private final JdbcClient jdbcClient;
    private final String schema;

    OrderRepository(JdbcClient jdbcClient, @Value("${platform.plugin.schema}") String schema) {
        this.jdbcClient = jdbcClient;
        this.schema = schema;
    }

    int count() {
        return jdbcClient.sql("select count(*) from \"" + schema + "\".orders")
            .query(Integer.class).single();
    }
}
```

**schema 名必须加双引号**：它是派生出的十六进制串，虽然不含特殊字符，但引用时保持一致性可避免与保留字或大小写折叠交互。

数据规则：

- 只能读写自己 schema 的表。
- 卸载不删除数据，schema 永久保留。
- 迁移**只向前**，不自动降级。写迁移时应当向后兼容（旧代码能读新结构），否则升级失败会卡死。

### 2.7 UI 清单与静态资源

```java
@Component
final class OrdersUiContribution implements PluginUiContribution {
    @Override
    public String route() { return "/orders"; }

    @Override
    public String label() { return "订单"; }

    @Override
    public String entryAsset() {
        return "/plugins/orders/1.0.0/assets/orders.js";
    }

    @Override
    public Set<String> requiredPermissions() { return Set.of("orders.read"); }
}
```

`entryAsset` 必须以 `/plugins/{pluginId}/` 开头并包含 `/assets/`。资源文件放在 `src/main/resources/assets/`。

**URL 中包含版本号**。响应带 `Cache-Control: max-age=31536000, immutable`，版本不变则客户端永不重新拉取。

## 3. 禁止事项

这些不是风格建议，破坏后会产生难以诊断的故障。

| 禁止 | 原因 |
| --- | --- |
| 声明 `SecurityFilterChain` | 绕过宿主认证链，插件端点权限失效 |
| 声明 `@ControllerAdvice` | **不生效**：advice 只从宿主上下文发现，插件内声明的会被静默忽略，你不会得到预期的异常转换 |
| 直接暴露内部 Bean 绕过 `invokeExtension` | 不受排空保护，停止时访问已关闭上下文 |
| 用 `implementation` 声明 Spring/PF4J | 归档含平台类副本，运行期 `ClassCastException` |
| 把 `@RestController` 放在入口类包之外 | 组件扫描不到 |
| 自己创建线程池或 `@Async` | 平台无法跟踪，停止时不会等待，卸载后泄漏 |
| 使用静态缓存保存插件对象 | 阻止类加载器回收 |
| 在 `PluginJob` 里无限循环 | 中断后不退出，停止会超时 |
| 假设 `platform.plugin.schema` 是插件 ID | 它是 SHA-256 派生的十六进制串 |

### 3.1 线程与 TCCL

平台会为以下四类执行设置插件 TCCL：

- 扩展方法调用
- 事件监听器
- 定时任务
- 迁移执行

**自己创建的线程不会得到 TCCL 设置**，也不会被停止流程等待。如果必须用线程，请在插件 `stop()` 语义之外自行管理——但没有安全的方式接入平台生命周期，因此**首选方案是不创建线程**。

### 3.2 卸载后的引用清理

卸载后插件类加载器能否回收取决于是否有残留引用。检查清单：

| 引用源 | 检查方式 |
| --- | --- |
| 静态字段持有插件对象 | 代码审查 |
| `ThreadLocal` | 搜索 `ThreadLocal` 使用 |
| 注册到外部单例的回调 | 检查是否有对应注销 |
| 缓存（如 Caffeine） | 确认缓存本身被关闭 |
| JDBC 驱动注册 | 不应在插件中 `DriverManager.registerDriver` |
| 日志 appender | 不应在插件中动态添加 |

当前**没有自动化泄漏检测**（Backlog P1）。多轮安装/卸载后 `Metaspace` 持续增长即说明存在泄漏。

## 4. 本地开发与验证

### 4.1 构建与打包

```bash
./gradlew :plugins:my-feature:jar
./gradlew assemblePlugins        # 复制示例插件到 build/plugins
```

### 4.2 安装到运行中的内核

```bash
curl -u admin:password -X POST \
  -F "archive=@build/libs/my-feature-1.0.0.jar" \
  http://localhost:8080/api/platform/plugins
```

需要 `ROLE_PLATFORM_ADMIN`。

### 4.3 启动/停止/升级/卸载

```bash
curl -u admin:password -X POST http://localhost:8080/api/platform/plugins/my-feature/start
curl -u admin:password -X POST http://localhost:8080/api/platform/plugins/my-feature/stop
curl -u admin:password -X POST -F "archive=@new.jar" \
  http://localhost:8080/api/platform/plugins/my-feature/upgrade
curl -u admin:password -X DELETE http://localhost:8080/api/platform/plugins/my-feature
```

### 4.4 排查启动失败

启动失败时插件进入 `FAILED`，**详细原因只在日志里**（`PluginInfo` 不含失败异常）。查看：

```bash
# 列出插件及状态
curl -u admin:password http://localhost:8080/api/platform/plugins

# 审计记录
curl -u admin:password "http://localhost:8080/api/platform/plugins/audit?limit=20"
```

常见启动失败原因：

| 现象 | 原因 |
| --- | --- |
| `Plugin endpoint must declare exactly one access policy` | 某个方法缺注解或两个都加了 |
| `Undeclared endpoint permission`（运行期） | `@RequiresPermission` 的权限没在 provider 里声明 |
| `Duplicate job id` | 任务 ID 在插件内重复 |
| `Invalid permission code` | 权限代码不符合 `[a-z][a-z0-9._-]{0,63}` |
| `Plugin migration locations must stay on the plugin classpath` | 迁移位置含 `..` 或不是 `classpath:` |
| `Plugin 'x' declares migrations but no DataSource is configured` | 宿主未配 `DataSource` 但插件要迁移 |
| `ClassCastException` / `LinkageError` | 归档含平台类副本，检查依赖声明 |

### 4.5 测试策略

插件自身的测试推荐两层：

1. **纯单元测试**：不启动 Spring，直接测业务逻辑。
2. **集成测试**：参考 `kernel-app/src/test/java/dev/microkernel/app/PluginGreetingHttpTest.java`，用真实 Spring Boot + 真实 JAR 安装。

平台侧对插件的验收依赖 `sample-greeting-plugin` 作为参考实现，覆盖六类贡献。

## 5. 版本与升级

### 5.1 版本格式

`x.y.z`，可带预发布后缀（如 `1.0.0-beta.1`）。升级时**只要求新旧版本字符串不同**，不禁止"升级"到语义上更低的版本。

### 5.2 升级失败的两种结局

| 情况 | 结果 |
| --- | --- |
| 新版本启动失败，未提交迁移 | 自动回滚到旧版本 |
| 新版本迁移已提交或状态未知 | **不回滚**，新版本 `FAILED`，需前向修复 |

因此**迁移脚本要保持向后兼容**：新版本迁移只做加列、加表、加索引，避免删列、改类型。这样即使新版本代码回滚，旧代码也能继续工作。

### 5.3 `Plugin-Requires`

```kotlin
microKernelPlugin {
    requires = ">=0.1.0"     // 内核版本约束
}
```

当前上传预检**不完整重放**内核版本与插件依赖约束，实际检查依赖 PF4J 加载阶段。不要依赖上传时被拒绝，要在开发阶段确认兼容性。

## 6. 常见问题

**Q：插件能注入宿主的 `DataSource` 吗？**

能。父上下文可见。但只能操作自己的 schema。

**Q：插件能读宿主的配置文件吗？**

能。`@Value` 可以从父上下文环境读取。这也意味着插件能看到宿主的全部配置项。

**Q：插件能调用其他插件的 Bean 吗？**

不能。子上下文之间互不可见。需要跨插件协作时应通过平台事件，或由内核提供共享扩展点。

**Q：为什么我的 `@Transactional` 没生效？**

需要 `compileOnly("org.springframework:spring-tx")`，并确保宿主已配置事务管理器。插件上下文会继承父上下文的事务基础设施。

**Q：停止时超时怎么办？**

先检查是否有长请求、长任务或未退出的线程。`platform.plugins.drain-timeout` 只影响 REST 排空；扩展、事件、任务的超时是硬编码 10 秒，无法调大。

**Q：插件卸载后数据还在吗？**

在。schema 不随卸载删除，当前也没有数据清除 API。

**Q：能同时安装同一插件的两个版本吗？**

不能。`pluginId` 唯一，新版本必须升级替换旧版本。