# FAILED 是诊断状态，不代表插件停止服务

Status: accepted

## 背景

停止插件时可能遇到排空超时：一个请求卡了 12 秒，而排空窗口是 10 秒。此时有两种选择：

1. 强制停止，丢弃在途请求。
2. 放弃停止，让插件继续服务。

选 2 之后，PF4J 状态应该是什么？

## 决策

**把"生命周期发生了什么"与"现在能不能服务"分成两个独立维度。**

- PF4J `PluginState` 记录诊断事实：刚才有一次停止失败了。
- 平台用一个独立的可用性判定决定是否把工作发给插件。

PF4J 状态停留在 `FAILED`，但平台可以报告"仍在服务"。

### 判定入口

```java
boolean isRestored(String pluginId) {
    AnnotationConfigApplicationContext context = contexts.get(pluginId);
    return retainedFailures.contains(pluginId) && context != null && context.isActive()
        && contributionRegistry.isActive(pluginId) && invocationTracker.isActive(pluginId);
}
```

（`PluginSpringContexts.java:169-173`）

四个条件全部成立才算"可服务"：失败被保留、上下文活着、贡献已恢复、扩展准入已重开。

### 服务能力的实际读取点

| 读取点 | 判定 |
| --- | --- |
| `PlatformPluginManager.getExtensionClasses` | `STARTED`，或 `FAILED` 且 `isServing` |
| `PlatformPluginManager.stopPlugin(id, deps)` | `FAILED` 且保留失败时走重试分支 |
| `PlatformPluginManager.unloadPlugin` | `FAILED` 且保留失败时返回 `false`（拒绝卸载） |
| `PluginRuntime.invokeExtension` | `STARTED`，或 `isServing` |
| `PluginRuntime.readPluginAsset` | `STARTED`，或 `isServing` |

## 否决的备选

**停止失败时把 PF4J 状态改回 `STARTED`**：会丢失"这次停止失败"的事实，运维看不出问题存在，也无法触发重试逻辑。而且 PF4J 内部状态被平台随意改写会破坏框架自身的一致性。

**停止失败时强制回到 `DISABLED`**：等于声称插件已停，但实际路由、任务、监听器可能仍在运行。这是最危险的选项——运维会以为流量已断。

**停止失败时直接停机**：即上面的备选 1。一次 12 秒的慢请求导致插件彻底不可用，与"优雅停机"的目标相反。

**新增一个自定义状态如 `DEGRADED`**：PF4J 的 `PluginState` 是枚举，扩展它需要 fork 或包装，成本高于收益。当前用"PF4J 状态 + 平台标记"两个维度表达已经足够。

## 后果

**收益**

- 一次慢请求不会让整个插件下线。
- 运维能看到故障（`FAILED`）同时知道服务未中断（可重试停止、路由仍工作）。
- 重试停止可以复用已有句柄，不重新执行迁移。

**代价——这是本 ADR 最贵的部分**

1. **`FAILED` 的语义变得依赖上下文**。看到 `FAILED` 不能直接判断服务状态，必须结合 `isRestored`。任何外部系统（监控、编排、管理界面）如果只读 PF4J 状态都会误判。

2. **管理 API 无法表达这个区别**。`PluginInfo` 只带 `id` / `version` / `state` / `description` / `requires`（`PluginRuntime.java:211-215`），没有"是否在服务"字段。管理界面只能显示 `FAILED`，无法告知运维"但它还在跑"。

3. **健康检查把 `FAILED` 一律判为 `DOWN`**（`PluginHealthIndicator`）。一个仍在正常服务的插件会让整个 `plugins` 健康组件 `DOWN`。若编排系统依据此重启进程，会把在服务的插件连带拖垮。

4. **禁止卸载**。`FAILED` + 保留失败时 `unloadPlugin` 返回 `false`，管理 API 得到 `409`。这是必要的（上下文和句柄还持有引用），但意味着运维必须先成功停止才能卸载。

## 当前状态的准确表述

| 层 | 能否区分"FAILED 但在服务" |
| --- | --- |
| 内核内部 | 能（`isRestored`） |
| 管理 API 响应 | **不能** |
| Actuator 端点 | **不能** |
| 健康检查 | **不能**（且一律 `DOWN`） |
| 指标 | **不能**（`platform.plugin.started` 只统计 `STARTED`） |

也就是说：**这套语义目前只在进程内被正确使用，所有对外接口都在丢失这个信息。**

## 补齐建议

按代价从低到高：

1. 在 `PluginEndpointSnapshot` 增加 `serving` 计数与每插件 `serving` 布尔——需要 `PluginRuntime` 暴露 `isServing`。
2. 在 `PluginInfo` 增加 `serving` 字段——影响管理 API 与 Actuator 响应形状，需确认调用方。
3. 健康检查拆成两个组件：`pluginsLifecycle`（反映 `FAILED`）与 `pluginsServing`（反映是否真在服务），并把前者移出 readiness 判定。

## 重新评估条件

- 排空超时在实际生产中很少发生：那么"停止失败仍可服务"的价值下降，可以简化为"失败即停机"，同时消除上述所有代价。
- 引入编排系统依赖健康检查做重启决策：必须先完成补齐建议 3，否则健康信号会引发错误重启。
- 需要多版本并行或灰度：`retainedFailures` 是按 `pluginId` 的集合，多版本会冲突，需改为按代次标识。

## 相关

- 实现：`kernel-core/.../PluginSpringContexts.java`、`kernel-core/.../PlatformPluginManager.java`、`kernel-app/.../PluginHealthIndicator.java`
- 设计：[lifecycle-state-machine.md](../design/lifecycle-state-machine.md)、[failure-recovery.md](../design/failure-recovery.md)、[security-observability.md](../design/security-observability.md#4-健康检查)