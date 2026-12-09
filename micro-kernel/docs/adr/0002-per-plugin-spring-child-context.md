# 每插件一个 Spring 子 ApplicationContext

Status: accepted

## 背景

插件需要依赖注入、生命周期回调、条件装配、`@Value` 注入等 Spring 能力。可选形态有：共享单一上下文、每插件独立上下文、每插件独立容器（非 Spring）。

## 决策

每个插件在启动时创建独立的 `AnnotationConfigApplicationContext`：

```java
AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
context.setParent(parentContext);            // 宿主上下文为父
context.setClassLoader(pluginClassLoader);   // 插件类加载器
context.getEnvironment().getPropertySources().addFirst(
    new MapPropertySource("pluginSchema", Map.of(
        "platform.plugin.schema", schemaName(pluginId),
        "plugin.version", descriptor.getVersion())));
context.scan(pluginEntryClass.getPackageName());
context.refresh();
```

停止时 `context.close()` 并移除注册。失败时可能保留上下文供诊断与重试。

## 否决的备选

**共享单一上下文，插件 Bean 全部注册到宿主**：插件停止无法按所有权批量销毁 Bean；Bean 名称冲突变成全局问题；`@ConditionalOnMissingBean` 等语义会被插件意外影响。热插拔的基本要求是"停止即释放"，这一点在单一上下文下无法保证。

**每插件独立非 Spring 容器**（如手工 new 或轻量 DI）：插件开发者失去 Spring 生态（`@Value`、`JdbcClient`、`@Transactional`、条件装配）。内部团队已经熟悉 Spring，切换成本高。

**Spring Boot 的 `SpringApplicationBuilder`**：每个插件起一套完整 Boot 自动配置，会重复创建 Tomcat、`DataSource`、Actuator 等基础设施，与"共享内核基础设施"的目标冲突。

## 后果

**收益**

- Bean 生命周期按插件边界管理，`context.close()` 一次性销毁插件全部单例。
- 可以注入父上下文的共享 Bean（`DataSource`、`JdbcClient`、注册表），不用重复创建。
- 插件可用 Spring 全部注解能力，开发体验与普通模块一致。
- 可以为每个插件注入专属属性（`platform.plugin.schema`、`plugin.version`）。

**代价**

- **不是安全边界**：父上下文可见意味着插件能拿到 `DataSource`、审计日志、指标注册表并随意使用。
- 父上下文引入耦合：内核 Bean 一旦暴露给插件，就是事实上的公开契约。
- 每个上下文有独立启动成本（扫描、refresh），插件数量多时启动变慢。
- 上下文关闭不代表类加载器可回收：任何残留引用（静态缓存、线程、`ThreadLocal`）都会阻止回收。

## 与"每插件唯一"的关系

`contexts.putIfAbsent(pluginId, context)` 保证同一插件 ID 只有一个上下文。重复启动会抛 `IllegalStateException("Spring context already started for plugin ...")`。这消除了"两个同名插件实例同时服务"的可能，代价是不支持同插件多版本并行——见 [ADR-0010](0010-single-node-first.md)。

## 重新评估条件

- 插件数量增长到启动时间不可接受，需要惰性加载或上下文复用。
- 需要同插件多版本并行（灰度、A/B），此时上下文键必须从 `pluginId` 改为 `pluginId + version`。
- 需要真正的资源隔离，此时应改为独立进程，子上下文方案不再适用。

## 相关

- 实现：`kernel-core/.../PluginSpringContexts.java`
- 设计：[architecture.md](../design/architecture.md#3-类加载与依赖边界)、[lifecycle-state-machine.md](../design/lifecycle-state-machine.md#7-启动步骤)