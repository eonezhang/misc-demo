# 插件生命周期状态机

- 状态：现行（对应 `0.1.0-SNAPSHOT`）
- 相关：[ADR-0006](../adr/0006-failed-is-not-unserviceable.md)、[failure-recovery.md](failure-recovery.md)

## 1. 两套状态必须分开理解

这是本文最重要的一点：**PF4J 状态与平台可用性是两个独立维度**。

```text
维度一：PF4J PluginState     —— 由 PF4J 维护，决定"框架认为插件发生了什么"
维度二：平台服务能力          —— 由平台维护，决定"现在还能不能把工作发给插件"
```

两者会合法地出现组合。最典型的是：一个停止操作因排空超时而失败，平台已经把贡献恢复并从新准入，插件**仍在正常服务**，但 PF4J 状态停留在 `FAILED`。

如果只看 PF4J 状态就把插件当作已停止，会造成误判：以为流量已断，实际仍在处理请求；或以为可以卸载，实际平台拒绝卸载。

## 2. PF4J 状态

| 状态 | 含义 | 如何进入 |
| --- | --- | --- |
| `CREATED` | 已从归档加载描述符，未解析依赖 | `loadPlugins()` / `loadPlugin(path)` |
| `DISABLED` | 依赖已解析，被显式禁用，不允许启动 | `disablePlugin(id)` 成功后 |
| `RESOLVED` | 依赖解析完成，可启动 | 内部解析阶段 |
| `STARTED` | 插件 `start()` 成功返回 | 启动成功 |
| `STOPPED` | 插件 `stop()` 成功返回，仍保留在运行时 | 停止成功 |
| `FAILED` | 生命周期某一步抛出异常 | 启动或停止抛异常 |

平台侧的进入条件（源码位置见括号）：

- `PlatformPluginManager.stopPlugin` 捕获到异常且 `PluginSpringContexts.retainsFailedPlugin(id)` 为真时，显式设置 `FAILED` 并记录 `failedException`（`PlatformPluginManager.java:42-53`）。
- `PluginRuntime.stopPlugin` 对已处于 `FAILED` 的插件先尝试一次 `pluginManager.stopPlugin(plugin)` 重试；重试后仍保留失败则继续抛错，不再走 `disablePlugin`。
- 重试停止成功后，`PlatformPluginManager.stopPlugin(id, stopDependents)` 会把状态改为 `STOPPED` 并清空 `failedException`（`PlatformPluginManager.java:104-117`）。

## 3. 平台服务能力

`PluginSpringContexts.isRestored(pluginId)` 是平台可用性的唯一判定入口，同时要求四个条件成立：

```java
retainedFailures.contains(pluginId)
    && context != null && context.isActive()
    && contributionRegistry.isActive(pluginId)
    && invocationTracker.isActive(pluginId)
```

（`PluginSpringContexts.java:169-173`）

四个条件对应的语义：

| 条件 | 不满足意味着 |
| --- | --- |
| `retainedFailures` 含该 ID | 这不是"失败后恢复"的场景，是正常启动/停止路径 |
| 上下文存在且 `isActive()` | Spring 子上下文已关闭，任何 Bean 访问都会失败 |
| 贡献代次 `isActive` | 至少一个贡献未恢复，或已进入不可逆清理 |
| 扩展租约 `isActive` | 扩展准入仍关闭，`invokeExtension` 会立刻抛异常 |

`contributionRegistry.isActive` 自身的判定是（`PluginContributionRegistry.java:259-263`）：

```java
generation.activated && !generation.stopping && !generation.paused && !generation.restorationFailed
```

任一为假则整个代次不可服务。

## 4. 组合状态矩阵

下表是**实际可能出现**的组合，以及每种组合下工作能否进入插件。

| PF4J 状态 | 平台服务能力 | 典型成因 | REST 请求 | 扩展调用 | 事件/任务 | 允许的操作 |
| --- | --- | --- | --- | --- | --- | --- |
| `STARTED` | 正常（非恢复路径） | 正常启动成功 | 可进入 | 可进入 | 运行 | 停止、升级、查看 |
| `DISABLED` | 无贡献 | 停止成功 | `404` | 抛异常 | 未调度 | 启动、卸载 |
| `STOPPED` | 无贡献 | 停止成功后 PF4J 内部状态 | `404` | 抛异常 | 未调度 | 启动、卸载 |
| `FAILED` | **可服务**（恢复成功） | 停止排空超时/撤销失败后完整恢复 | 可进入 | 可进入 | 运行 | 重试停止、查看；**禁止卸载** |
| `FAILED` | **不可服务**（恢复不完整或已最终清理） | 恢复本身失败，或部分贡献已 `completeRevoke` | `503`/`404` 取决于路由是否仍在 | 抛异常 | 已撤销 | 仅重试停止 |
| `FAILED` | **不可服务**（启动失败保留） | 启动时补偿撤销未完成 | 无路由 | 抛异常 | 未启动 | 仅重试停止 |
| `CREATED` | 无 | 刚加载未启动，或启动失败已清理 | `404` | 抛异常 | 未调度 | 启动、卸载 |

**"允许的操作"一列的含义**：`unloadPlugin` 在 `FAILED + retainsFailedPlugin` 时直接返回 `false`（`PlatformPluginManager.java:56-63`），因此管理 API 的卸载会得到 `409`。这是刻意的：上下文、贡献句柄和失败代次都还持有引用，此时卸载会让这些对象悬空。

## 5. 状态转换

```mermaid
stateDiagram-v2
    [*] --> CREATED: loadPlugin
    CREATED --> STARTED: startPlugin 成功
    CREATED --> FAILED: startPlugin 抛异常（补偿完成）
    CREATED --> FAILED: 补偿撤销未完成（保留上下文）

    STARTED --> DISABLED: stopPlugin 成功
    STARTED --> FAILED: 排空超时 / 撤销失败<br/>（可能仍可服务）

    FAILED --> STOPPED: 重试 stopPlugin 成功
    FAILED --> FAILED: 重试 stopPlugin 再次失败

    DISABLED --> STARTED: startPlugin 成功
    DISABLED --> [*]: uninstallPlugin
    STOPPED --> [*]: uninstallPlugin
    STOPPED --> STARTED: startPlugin 成功
```

注意图中 `FAILED --> FAILED` 这条自环：**重试停止失败不改变状态**，插件仍在 `FAILED`，下次仍可重试。这条路径必须幂等，见 [contribution-model.md](contribution-model.md)。

## 6. 生命周期入口语义

`PluginRuntime` 是对外唯一门面（`PluginRuntime.java`）：

| 操作 | 当前语义 | 失败时的状态 |
| --- | --- | --- |
| `start()` | `loadPlugins()` 后 `startPlugins()` | 单个插件失败不阻断其他插件；失败的进 `FAILED` |
| `installPlugin(path)` | 加载归档后立即启动该插件 | 启动失败保留可诊断状态，归档可能已就位 |
| `startPlugin(id)` | `enablePlugin` + `startPlugin`；未到 `STARTED` 抛异常 | `FAILED` 或 `CREATED` |
| `stopPlugin(id)` | 若为 `FAILED` 先重试停止，再 `disablePlugin` | 失败保持 `FAILED`，可能仍可服务 |
| `unloadPlugin(id)` | 从 PF4J 运行时卸载 | `FAILED` 且保留失败时拒绝 |
| `uninstallPlugin(id)` | PF4J 删除插件及归档 | 撤销未完成时拒绝 |
| `plugins()` / `plugin(id)` | 读 `volatile Snapshot` | 无副作用 |
| `readPluginAsset(...)` | 仅 `STARTED` 或可服务的 `FAILED` 且版本匹配时返回 | 返回 `Optional.empty()` |
| `close()` | 停止并卸载全部插件 | — |

`startPlugin` 的异常映射值得注意：它沿 `getCause()` 链查找，优先抛出 `PluginMigrationCommittedException` 与 `PluginRevocationException`，让管理 API 能区分"可以重试"和"必须前向修复"（`PluginRuntime.java:102-115`）。

## 7. 启动步骤

`PluginSpringContexts.start` 的确切顺序（`PluginSpringContexts.java:23-66`）：

1. 新建 `AnnotationConfigApplicationContext`。
2. 父上下文设为宿主上下文，使插件可注入内核提供的共享 Bean。
3. 上下文类加载器设为插件 `PluginClassLoader`。
4. 注入 `platform.plugin.schema`（由插件 ID 派生）和 `plugin.version`。
5. 临时替换当前线程 TCCL 为插件类加载器。
6. **`invocationTracker.register(pluginId)`**——必须是第一步动作，先建立租约状态。
7. 从插件入口类所在包开始组件扫描。
8. `context.refresh()` 创建插件 Bean。
9. `contributionRegistry.apply(pluginId, context)` 按 `order` 升序准备全部贡献。
10. `contexts.putIfAbsent(pluginId, context)`——重复启动在此抛 `IllegalStateException`。
11. `contributionRegistry.activate(pluginId)` 统一激活。
12. `invocationTracker.activate(pluginId)` 开放扩展准入。
13. `finally` 恢复 TCCL。

步骤 9 与 11 分开是设计要点：所有贡献准备完成前，没有任何一类资源对外可见。

**进入第 6 步之后、第 12 步之前，插件是不可服务的**：租约已登记但未 `activate`，此时 `invokeExtension` 会被拒绝。

## 8. 停止步骤

`PluginSpringContexts.stop` 严格三段（`PluginSpringContexts.java:89-137`）：

| 阶段 | 动作 | 失败处理 |
| --- | --- | --- |
| 1 | `contributionRegistry.revoke(pluginId)`——按逆序撤销全部贡献，关闭各子系统新工作准入并等待在途工作 | 标记 `retainedFailures`，恢复两个跟踪器，抛异常 |
| 2 | `invocationTracker.drain(pluginId)`——关闭扩展准入并等待在途调用归零 | 同上 |
| 3 | `contributionRegistry.completeRevoke(pluginId)`——不可逆清理 | 贡献已由注册表恢复为 `ACTIVE`，只需重开扩展准入 |
| 4 | `context.close()` | 抛 `PluginRevocationException` 并保留失败 |
| 5 | 移除上下文、租约、失败标记 | — |

阶段 1 期间**扩展准入仍然开放**，原因见 [ADR-0005](../adr/0005-three-phase-stop-and-drain-order.md)：正在排空的请求、任务和监听器正是会回调插件扩展的代码。提前关闭会让"插件仍在注册路由但请求返回 500"。

阶段 4 之前有一项断言：`contributionRegistry.hasContributions(pluginId)` 必须为假。这保证 `completeRevoke` 真的清空了注册表，而不是静默跳过某个句柄。

## 9. 对管理层的建议

管理层和运维查询插件时，**不要用 PF4J 状态单独判断可用性**。可按如下顺序推断：

```text
PF4J = STARTED                            → 在服务
PF4J = FAILED 且恢复成功（isRestored）      → 仍在服务，但存在未解决的故障
PF4J = FAILED 且恢复不完整                  → 不可服务，仅允许重试停止
PF4J = DISABLED / STOPPED                  → 不在服务
```

当前 `PluginInfo` 只携带 `id`、`version`、`state`、`description`、`requires`（`PluginRuntime.java:211-215`），**不包含**"是否恢复服务"字段。因此管理 API 无法从响应中区分"FAILED 但在服务"与"FAILED 且已停服"。这是已知缺口：健康检查同样只按 `FAILED` 判定 `DOWN`，见 [security-observability.md](security-observability.md#4-健康检查)。

补齐方式是在 `PluginInfo` 增加可用性字段，或在 Actuator 端点增加派生状态；两者都涉及 API 形状变更，应先确认调用方。