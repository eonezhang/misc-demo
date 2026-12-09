# 采用 PF4J 本体，自行桥接 Spring，不引入 pf4j-spring

Status: accepted

## 背景

需要一套插件框架，负责插件发现、描述符解析、依赖解析、类加载隔离、扩展发现与生命周期状态机。宿主是 Spring Boot 应用，插件需要依赖注入。

## 决策

使用 PF4J 3.16.1 作为插件框架，**不使用 `pf4j-spring` 集成模块**。平台自行实现两处桥接：

1. `PlatformPluginManager extends DefaultPluginManager`，覆写 `startPlugin(PluginWrapper)` 委托给 `PluginSpringContexts.start`。
2. 覆写 `createExtensionFactory()` 返回 `SpringExtensionFactory`，让扩展实例来自插件 Spring 容器而非 PF4J 直接无参构造。

`PlatformPlugin` 基类把 `Plugin.start()` / `stop()` 固定委托给 `PluginLifecycle`，业务插件通常只需提供构造器。

## 否决的备选

**`pf4j-spring`**：它提供 `SpringPlugin`、`SpringPluginFactory` 等便利，但隐藏了扩展工厂的构造时机，并且其生命周期钩子与平台的"先 apply 后 activate"两段式语义不吻合。当需要精确控制"什么时候允许插件接收请求"时，框架层的默认时序会变成阻碍。

**自研完整框架**：放弃 PF4J 意味着自行实现描述符解析、依赖拓扑排序、`PluginClassLoader`、扩展索引与状态机。这些都已稳定且被广泛验证，重新实现的风险远大于控制力收益。

**Spring 原生 `ApplicationContext` 层级 + 自定义发现**：没有 PF4J 的插件描述符与依赖模型，需要自建 manifest 与版本约束，等价于重写 PF4J。

## 后果

**收益**

- 生命周期时序完全可控：`PluginSpringContexts` 决定 apply / activate / revoke / completeRevoke 的边界。
- PF4J 的成熟部分（描述符、依赖、类加载、扩展索引）无需重建。
- 可以针对"停止失败仍可服务"这类非标准语义做定制，不受框架默认行为限制。

**代价**

- 平台必须自行处理 TCCL 设置与恢复、Web 注册、资源回收、扩展实例来自哪个容器。
- `kernel-api` 直接暴露 PF4J 类型（`ExtensionPoint`、`PluginWrapper`、`Plugin`），因此 **PF4J 升级是公开契约变更**，需按 API 兼容性处理。
- 需要覆写 `unloadPlugin`、`stopPlugin(String, boolean)`、`getExtensionClasses` 等多处 PF4J 内部行为，这些覆写与 PF4J 版本耦合较紧。

## 重新评估条件

- PF4J 大版本升级且 `DefaultPluginManager` 的扩展点发生变化（当前覆写了 6 个方法）。
- 需要加载不可信插件，必须改为进程隔离——届时 PF4J 的类加载隔离价值下降，可能整体替换。
- `pf4j-spring` 提供"延迟激活"语义且经过验证，可考虑迁移以削减自有代码量。

## 相关

- 实现：`kernel-core/.../PlatformPluginManager.java`、`kernel-core/.../SpringExtensionFactory.java`、`kernel-api/.../PlatformPlugin.java`
- 设计：[architecture.md](../design/architecture.md)、[runtime-contributions.md](../design/runtime-contributions.md#1-同步扩展调用)