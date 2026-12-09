# 采用可逆贡献协议管理六类插件资源

Status: accepted

## 背景

插件贡献六类资源：数据库迁移、权限点、事件监听、定时任务、UI 清单、REST 路由。它们的生命周期差异极大：

| 资源 | 撤销需要等待在途工作 | 可重建 | 存在不可逆副作用 |
| --- | --- | --- | --- |
| 迁移 | 否 | 是 | **是** |
| 权限 | 否 | 是 | 否 |
| 事件 | 是 | 是 | 否 |
| 任务 | 是 | 是 | 否 |
| UI | 否 | 是 | 否 |
| REST | 是 | 是 | 否 |

如果每类资源各自实现注册与注销，必然产生不一致：某类资源停止时没有排空，某类资源启动失败没有回滚，某类资源的撤销顺序与其他冲突。

## 决策

定义统一协议，把差异压缩到**五个动作的语义**，把顺序与失败处理上提到注册表层。

```java
interface PluginContributionHandler {
    int order();
    PluginContribution apply(String pluginId, ConfigurableApplicationContext ctx);
}

interface PluginContribution {
    void activate();                                    // 使贡献对外可见
    void revoke();                                      // 停止准入并等待在途工作
    void restore();                                     // 撤销失败后恢复准入
    void completeRevoke();                              // 不可逆清理
    default boolean hasCommittedChanges() { return false; }
}
```

注册表 `PluginContributionRegistry` 按 `pluginId` 维护一个 `Generation`，每个条目三态：`ACTIVE → PAUSED → COMPLETED`。

### 关键设计点：准备与激活分离

`apply()` 只做准备（扫描、校验、构造句柄），`activate()` 才让贡献对外可见。两者之间插入"全部处理器都 `apply` 成功"这个栅栏，保证**没有任何一类资源在插件尚未完整就绪时提前接收工作**。

初始 `apply` 失败时，只有已成功返回的贡献在列表里，补偿只需处理这些；`activate` 失败时，全部条目都在列表里但需通过状态判断哪些真的被激活过。

### 关键设计点：`COMPLETED` 是吸收态

```java
private static boolean isRestorable(Generation generation) {
    return generation.entries.stream().noneMatch(entry -> entry.state == State.COMPLETED);
}
```

只要有任一 `completeRevoke()` 成功，整个代次不可恢复。原因是清理动作不可重建（线程池已关闭、MVC 映射已注销、订阅已移除）。允许部分恢复会产生"路由已注销但代次报告健康"的更危险状态。

## 否决的备选

**每类资源独立管理生命周期**：实现简单，但停止顺序、失败回滚、恢复语义会在六处重复实现，且必然随时间漂移。

**用 Spring 的 `SmartLifecycle` 统一管理**：Spring 的生命周期是全局有序的 phase，不是按插件分组的。多个插件的同一 phase 会交错执行，无法表达"插件 A 全部撤销完再撤 B"。

**两态协议（只有 register/unregister）**：没有 `restore()` 就无法在"排空超时"后继续服务，只能停机。这会让一次 10 秒的长请求导致插件彻底不可用。

**四态但允许从 `COMPLETED` 回到 `ACTIVE`**：见上，清理不可重建。

## 后果

**收益**

- 新增资源类型只需实现一个 handler 和一个 contribution，顺序、回滚、恢复由注册表统一处理。
- 停止失败后插件可以继续服务，服务可用性与诊断状态解耦（见 [ADR-0006](0006-failed-is-not-unserviceable.md)）。
- 重试停止天然支持：跳过已 `PAUSED` / `COMPLETED` 的条目，复用原句柄。

**代价**

- **每个贡献实现都必须幂等**。`revoke()` 可能在从未 `activate()` 的情况下被调用（初始状态都是 `ACTIVE`，补偿时统一撤销）；`completeRevoke()` 可能被重复调用。
- 处理器作者必须正确区分"准备"与"开放"：把可见动作写进 `apply()` 会破坏两段式保证。
- `order()` 的取值成为隐式契约。插入新处理器时需要判断它相对迁移、权限、REST 的位置。
- 注册表本身成为复杂状态机（`activated` / `stopping` / `paused` / `restorationFailed` 四个 `volatile` 标志的组合），阅读与修改成本高。

## 重新评估条件

- 出现第七类资源且其撤销语义无法用四个动作表达（例如需要"部分撤销"）。
- 需要跨插件的贡献依赖（插件 A 的路由依赖插件 B 的权限），当前协议只按单插件分组。
- 事务性贡献需求：当前 `hasCommittedChanges` 是人工标记的布尔值，不是真正的两阶段提交。

## 相关

- 实现：`kernel-core/.../PluginContributionRegistry.java`、`kernel-api`（各贡献契约）
- 设计：[contribution-model.md](../design/contribution-model.md)、[runtime-contributions.md](../design/runtime-contributions.md)