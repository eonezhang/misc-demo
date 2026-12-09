# 停止分三阶段，扩展准入最后关闭

Status: accepted

## 背景

停止插件时必须同时满足两个相互冲突的要求：

1. **不能有新工作进入**：否则停止永远无法完成。
2. **在途工作必须能跑完**：否则会中断业务、留下不一致状态。

但"在途工作"本身会回调插件：一个正在处理的 HTTP 请求会调用插件扩展，一个正在运行的任务会调用插件 Bean，一个事件监听器正在插件代码里执行。如果先关闭扩展准入，这些"正在收尾的工作"会在自己的扩展调用上失败。

## 决策

停止严格分三个阶段，顺序不可调换：

```text
阶段 1: contributionRegistry.revoke()
        ├─ 按逆序撤销 REST → UI → Job → Event → Permission → Migration
        ├─ 各子系统关闭新工作准入并等待在途工作归零
        └─ 扩展准入仍然开放  ← 关键

阶段 2: invocationTracker.drain()
        └─ 关闭扩展准入，等待在途扩展调用归零

阶段 3: contributionRegistry.completeRevoke()
        ├─ 按逆序执行不可逆清理
        └─ 之后才 context.close()
```

## 为什么扩展准入必须留到阶段 2

阶段 1 排空的正是**会回调插件的代码**：

| 正在结束的工作 | 它会做什么 |
| --- | --- |
| 在途 REST 请求 | 调用插件 controller → 调用插件扩展 |
| 运行中的任务 | 执行 `PluginJob.execute()` → 通常调用插件服务 Bean |
| 正在处理的事件 | 执行 `listener.onEvent()` → 同上 |

如果在阶段 1 就关闭扩展准入，这些调用会抛 `IllegalStateException("Plugin is not accepting extension invocations: ...")`。

后果不是"停止变快"，而是**插件仍在注册路由却对请求返回 500**：客户端看到的是服务故障，而不是优雅停机。更糟的是这些请求已经在计数中，`revoke` 会一直等到它们失败退出，等于把 10 秒排空窗口耗在制造错误上。

## 否决的备选

**一次排空（先关扩展，再撤全部贡献）**：见上，产生假故障。

**两阶段（撤销贡献 + 关闭扩展同时进行）**：需要所有子系统与扩展租约共享一个"准入门"，但它们的在途计数语义不同（请求数 vs 扩展调用数），合并会让计数逻辑失真。

**四阶段（先关扩展准入，等待归零，再排空贡献）**：会把"必须完成的收尾工作"直接掐死，是最差的选择。

**不排空，强制中断**：业务侧会出现半提交、半写入。对于有数据库的插件不可接受。

## 后果

**收益**

- 停止期间插件不会向客户端暴露假故障。
- 在途请求、任务、事件都有机会正常完成。
- 失败后可以完整恢复（见下）。

**代价**

- 停止时间 = max(各子系统排空时间) + 扩展排空时间，最坏情况接近 20 秒（各 10 秒）。
- 三阶段的顺序与失败处理分散在 `PluginSpringContexts.stop` 与注册表两处，理解成本高。
- 任一阶段失败都要恢复**两个**跟踪器，且恢复有顺序要求（先贡献、后扩展）。

## 失败恢复的连带约束

`restoreTrackers` 体现了一个不显眼但重要的规则：

```java
if (!contributionRegistry.isActive(pluginId)) {
    contributionRegistry.restore(pluginId);
}
if (!contributionRegistry.isActive(pluginId)) {
    return;   // 贡献没恢复，扩展准入也不重开
}
invocationTracker.restore(pluginId);
```

**扩展准入只在贡献真正恢复后才重开**。否则会出现"请求能进（路由还在）但一调扩展就失败"的窗口——正是本 ADR 要避免的故障形态。

## 重新评估条件

- 引入需要更长排空时间的子系统，三阶段总耗时超出可接受范围：应改为可配置的分阶段超时，而不是缩短默认值。
- 出现"阶段 1 与阶段 2 之间必须插入新步骤"的需求：这说明协议缺少一个动作，应先改 [ADR-0004](0004-reversible-contribution-protocol.md)，而不是在本流程里加临时步骤。
- 支持并行停止多个插件：当前所有阶段都在 `synchronized` 下串行，会显著拉长整体停机时间。

## 相关

- 实现：`kernel-core/.../PluginSpringContexts.java`（`stop` 方法与 Javadoc 完整记录了推理）
- 设计：[contribution-model.md](../design/contribution-model.md#4-代次generation与三态机)、[lifecycle-state-machine.md](../design/lifecycle-state-machine.md#8-停止步骤)