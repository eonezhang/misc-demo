# 架构与模块边界

- 状态：现行（对应 `0.1.0-SNAPSHOT`）
- 相关：[ADR-0001](../adr/0001-pf4j-with-owned-spring-bridge.md)、[ADR-0002](../adr/0002-per-plugin-spring-child-context.md)、[ADR-0003](../adr/0003-kernel-first-classloading-compileOnly.md)

## 1. 分层结构

```text
kernel-app ──> kernel-core ──> kernel-api ──> PF4J
     │              │
     │              └──────────> Spring Context / JDBC / TX / Flyway
     └─────────────────────────> Spring MVC / Security / Actuator

sample-greeting-plugin ──compileOnly──> kernel-api + Spring API
build-logic ────────────────> 插件构建约定，不进入运行时依赖
```

依赖方向单向：`kernel-api` 不认识任何上层，`kernel-core` 不认识 HTTP，`kernel-app` 才引入 Web 与安全。

## 2. 模块职责

| 模块 | 职责 | 不应承担的职责 |
| --- | --- | --- |
| `kernel-api` | 插件基类、生命周期桥接、扩展点、事件、任务、迁移、权限和 UI 契约 | 数据库、Web 路由、调度和插件管理实现 |
| `kernel-core` | PF4J 管理器、Spring 子上下文、扩展实例解析、贡献协调、事件、任务、迁移及注册表 | HTTP 接口和 Spring Security 配置 |
| `kernel-app` | 可执行宿主、动态 MVC、请求跟踪、安全管理 API、静态资源、审计、健康和指标 | 具体业务插件逻辑 |
| `build-logic` | 插件 Manifest、共享依赖、扩展索引和基础归档检查 | 运行时生命周期管理 |
| `plugins/sample-greeting-plugin` | 覆盖主要贡献类型的参考实现和测试插件 | 平台通用能力 |

### 2.1 kernel-api

`kernel-api` 是唯一被插件编译期依赖的模块。当前包含：

| 类型 | 用途 |
| --- | --- |
| `PlatformPlugin` | 插件入口基类，把 `start()` / `stop()` 固定委托给 `PluginLifecycle` |
| `PluginLifecycle` | PF4J 与平台生命周期的桥接接口 |
| `GreetingExtension` | 示例扩展点，继承 PF4J `ExtensionPoint` |
| `GreetingRequested` | 示例平台事件 |
| `PlatformEvent` / `PlatformEventListener` | 事件契约 |
| `PluginJob` | 定时任务契约 |
| `PluginMigrationProvider` | 数据库迁移位置声明 |
| `PluginPermission` / `PluginPermissionProvider` | 权限点声明 |
| `PluginUiContribution` / `PluginUiEntry` | UI 清单贡献 |
| `PublicEndpoint` / `RequiresPermission` | 端点访问策略注解 |

关键约束：**`kernel-api` 直接暴露 PF4J 类型**（`ExtensionPoint`、`PluginWrapper`、`Plugin`）。因此 PF4J 是公开契约的一部分，升级 PF4J 必须按 API 兼容性变更处理，不能当作内部实现升级。

`GreetingExtension` 与 `GreetingRequested` 目前位于 `kernel-api` 而非示例插件，说明示例扩展点尚未外置。新增真实扩展点时应先决定：留在 `kernel-api`（意味着一等公民契约）还是移入提供方插件（意味着需要跨插件引用）。当前没有跨插件契约机制。

### 2.2 kernel-core

不依赖 Web 的生命周期与协调层。主要类型：

| 类型 | 职责 |
| --- | --- |
| `PluginRuntime` | 生命周期门面，对外暴露启停、安装、卸载、快照、扩展调用与资源读取 |
| `PlatformPluginManager` | 继承 `DefaultPluginManager`，桥接 Spring 子上下文与扩展工厂 |
| `PluginSpringContexts` | 每插件子上下文的创建、刷新、关闭与失败保留 |
| `PluginContributionRegistry` | 贡献代次的 apply / activate / revoke / completeRevoke / restore |
| `PluginInvocationTracker` | 扩展调用租约与排空 |
| `SpringExtensionFactory` | 让 PF4J 扩展实例来自插件 Spring 容器 |
| `PlatformEventBus` | 进程内异步事件总线 |
| `PluginJobScheduler` | 单节点定时任务调度 |
| `PluginPermissionRegistry` / `PluginUiRegistry` | 权限与 UI 清单注册表 |
| 六个 `Plugin*ContributionHandler` | 各子系统的贡献发现与生命周期 |

`PluginRuntime` 依赖 `ApplicationContext` 但只用于创建子上下文，不感知 HTTP。

### 2.3 kernel-app

可执行宿主，负责所有与 Web、安全和运维相关的部分：

| 类型 | 职责 |
| --- | --- |
| `MicroKernelApplication` | Spring Boot 启动类 |
| `PluginConfiguration` | 注册 `PluginRuntime` Bean，`initMethod=start`、`destroyMethod=close` |
| `PluginContributionsConfiguration` | 注册事件总线、任务调度、注册表和六个贡献处理器 |
| `PluginRequestMappingHandlerMapping` | 扫描插件控制器并加 `/api/plugins/{pluginId}` 前缀 |
| `PluginRequestTracker` | 权限判定、请求计数与排空 |
| `PluginMvcConfiguration` | 安装自定义 handler mapping，把跟踪器限制在插件路由 |
| `PluginSecurityConfiguration` | 全局安全链 |
| `PluginManagementController` / `PluginManagementService` | 管理 API 与归档治理 |
| `PluginAssetController` / `PluginUiManifestController` | 静态资源与 UI 清单 |
| `PluginAuditLog` / `PluginMetrics` / `PluginHealthIndicator` / `PluginActuatorEndpoint` | 可观测性 |

### 2.4 build-logic

`dev.microkernel.plugin` convention plugin 为插件工程统一设置：

- 应用 `java-library`，Java 25 toolchain，`options.release = 25`，UTF-8 编码。
- 自动添加 `kernel-api` 与 Spring Boot BOM 为 `compileOnly`。
- 添加 PF4J 为 `annotationProcessor`（生成扩展索引）。
- 写入 `Plugin-Id`、`Plugin-Version`、`Plugin-Provider`、`Plugin-Class`、`Plugin-Requires`。
- 构建后检查归档，禁止包含 `org/springframework/`、`org/pf4j/`、`dev/microkernel/api/` 下的类。

检查范围只覆盖三个包前缀。Jakarta、日志 API、Jackson 与嵌套依赖的副本仍可能进入归档，需由 `bootJar` 外置插件测试和后续构建检查补齐。

## 3. 类加载与依赖边界

### 3.1 契约

- 插件拥有独立的 `PluginClassLoader` 和 Spring 子上下文。
- `kernel-api`、PF4J、Spring、Jakarta、日志 API 和 Jackson 等共享类型由内核提供。
- 插件将平台依赖声明为 `compileOnly`，只有私有第三方依赖才随插件归档分发。
- 插件代码、事件线程和任务线程执行时使用正确的插件 TCCL，避免资源与类型解析落到错误的类加载器。
- 卸载后不应有静态缓存、线程、`ThreadLocal`、监听器或注册表继续持有插件对象。

### 3.2 当前实现状态

`PlatformPluginManager` **没有显式覆写类加载策略**，依赖 `DefaultPluginManager` 默认行为。因此"共享类型只有一份"目前靠两个外部手段保证：

1. convention plugin 的归档检查（三个前缀）。
2. `kernel-app` 测试中 `java -jar` 外置插件目录的运行验证。

这是现存最大的架构风险：一旦插件私有依赖里出现 Spring 或 PF4J 的传递副本，症状是运行期 `ClassCastException` 或 `LinkageError`，且错误位置与根因相距很远。补齐显式策略见 [Backlog P0](../../backlog/2026-12-01-spring-boot-pf4j-microkernel.md)。

### 3.3 TCCL 使用点

| 位置 | 目的 |
| --- | --- |
| `PluginSpringContexts.start` | 子上下文扫描与 `refresh` 时解析插件资源 |
| `PluginSpringContexts.stop` | 关闭子上下文时插件 Bean 的销毁逻辑 |
| `PluginRuntime.invokeExtension` | 扩展方法执行期间 |
| `PlatformEventBus.dispatchAsync` | 事件监听器执行期间 |
| `PluginJobScheduler.dispatch` | 任务执行期间 |
| `PluginMigrationContributionHandler.apply` | Flyway 用插件类加载器读取迁移脚本 |

所有位置都采用"保存原值 → 设置 → `finally` 恢复"的写法，不依赖继承。

## 4. 运行时对象图

```mermaid
classDiagram
    class PluginRuntime {
        +start()
        +installPlugin(path)
        +startPlugin(id)
        +stopPlugin(id)
        +unloadPlugin(id)
        +uninstallPlugin(id)
        +invokeExtension(ext, fn)
        +readPluginAsset(id, ver, path)
        +close()
    }
    class PlatformPluginManager {
        +startPlugin(wrapper)
        +stopPlugin(wrapper)
        +createExtensionFactory()
    }
    class PluginSpringContexts {
        +start(wrapper)
        +stop(id, classLoader)
        +getBean(id, type)
        +isRestored(id)
    }
    class PluginContributionRegistry {
        +apply(id, ctx)
        +activate(id)
        +revoke(id)
        +completeRevoke(id)
        +restore(id)
    }
    class PluginInvocationTracker {
        +acquire(id)
        +drain(id)
        +restore(id)
    }
    PluginRuntime --> PlatformPluginManager
    PlatformPluginManager --> PluginSpringContexts
    PluginSpringContexts --> PluginContributionRegistry
    PluginSpringContexts --> PluginInvocationTracker
```

调用方向始终是 `Runtime → Manager → SpringContexts → Registry`，反向依赖只出现在 PF4J 回调（`PlatformPlugin.start()` 通过 `PluginLifecycle` 回到 `PlatformPluginManager`）。

## 5. 并发模型

| 层 | 控制方式 | 覆盖范围 |
| --- | --- | --- |
| `PluginRuntime` | 方法级 `synchronized` | 所有生命周期变更串行化 |
| `PluginManagementService` | 方法级 `synchronized` | 管理操作串行化（含文件移动） |
| `PluginContributionRegistry` | 按 `Generation` 对象加锁 | 同一插件代次的贡献操作串行 |
| `PluginInvocationTracker` | 实例锁 + 每插件状态锁 | 租约计数与排空 |
| `PluginRequestTracker` | `volatile` 快照 + 每插件状态锁 | 路由所有者映射与请求计数 |
| `PluginSpringContexts` | `ConcurrentHashMap` + `volatile` 标志 | 上下文表与保留失败集合 |

均属**单进程内并发控制，不构成跨节点锁**。多实例部署时同一插件会在每个节点独立加载、独立调度、独立迁移，见 [ADR-0010](../adr/0010-single-node-first.md)。

`PluginRuntime` 用 `volatile Snapshot` 把读路径与写路径分开：管理 API、健康检查和 Actuator 读快照而不触碰 PF4J 内部 `HashMap`，避免在生命周期变更的临界区内遍历检查（`PluginRuntime.java:21-25` 的注释说明了这个动机）。

## 6. 边界纪律

以下约束不是风格偏好，破坏后会直接产生故障：

1. **插件不得自行创建 `SecurityFilterChain`**——宿主安全链是唯一的认证入口，插件自定义链会绕过 `PluginRequestTracker` 的端点级权限判定。
2. **插件不得声明 `@ControllerAdvice`**——全局异常处理属于宿主，插件的 advice 会改变非插件路由的响应。
3. **插件不得直接暴露内部 Bean 绕过 `invokeExtension`**——绕过调用租约的调用在停止期间不会被排空等待，表现为停止后仍访问已关闭上下文。
4. **`kernel-core` 不得引入 Web 依赖**——一旦引入，插件运行时便与 Servlet 容器绑定，无法用于非 Web 宿主。
5. **`kernel-api` 不得引入实现依赖**——插件会连实现一起 `compileOnly`，导致运行期类型重复。