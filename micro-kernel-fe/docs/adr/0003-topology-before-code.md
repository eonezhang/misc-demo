# 依赖拓扑在加载任何 Remote 代码之前解析，失败拒绝整份清单

Status: accepted

## 背景

插件可以声明依赖（`dependencies: [{ id, range }]`）。依赖有两类问题：

- **静态问题**：依赖缺失、版本不满足、存在环。这些可以在任何代码执行前判定。
- **动态问题**：被依赖插件加载失败、激活超时、激活时报错。这些只能在实际尝试后才知道。

同时还有"坏一个插件怎么办"的策略选择：跳过坏的继续，还是整体拒绝？

## 决策

依赖校验与拓扑排序在**加载任何 Remote 代码之前**完成，由 `registerDiscovery` 同步执行：

```text
validateDiscovery（schema / ID / semver / URL / 信任 origin）
  → resolveActivationOrder（同步纯函数）
      ├ 依赖缺失        → DEPENDENCY_MISSING
      ├ 版本不满足      → VERSION_INCOMPATIBLE
      ├ 存在环          → DEPENDENCY_CYCLE
      └ 通过            → Kahn 拓扑序 + 同层字典序
  → 返回 { revision, order }
```

**任一静态问题 → 抛错，整份清单拒绝。** 不跳过坏插件。

拓扑序保证被依赖者先激活：`dependent` 在 `greeting` 之后激活，因此它能读取 `greeting` 已发布的贡献。

排序的确定性来自"同层按 ID 字典序"（`queue.sort()` 每次取字典序最小的就绪节点）。这保证同一份清单在任何机器上都得到相同的激活顺序，使 E2E 断言与故障复现稳定。

实现：`packages/kernel/src/dependencies.ts`、`packages/kernel/src/manifest.ts`。

## 否决的备选

**边加载边发现依赖**（加载到插件时才知道它依赖谁）：此时坏人已经执行了插件代码，且部分插件已经激活——要回滚就得撤销已激活的插件，把"清单有问题"升级成"运行时故障"。

**跳过坏依赖，激活其余**：清单是部署单元的一致性快照（带 `revision`）。出现坏依赖说明发布流程已经失效——某次部署漏了插件，或版本号没跟上。静默降级会让这个信号消失在日志里，直到用户报告"某个菜单不见了"。

**只校验直接依赖，不校验传递依赖**：环检测需要完整图，跳过传递关系会让 `DEPENDENCY_CYCLE` 无法被发现。

**按清单书写顺序激活**（不做拓扑）：清单顺序是部署人员的书写习惯，不是语义声明。依赖顺序应当由声明推导，而非由数组下标决定。

**同层按清单顺序而非字典序**：清单顺序会随人编辑而变，导致激活顺序抖动，E2E 变得不稳定。

## 后果

**收益**

- 静态错误（缺依赖、版本不符、成环）在**执行任何插件代码之前**暴露，攻击面与副作用面最小。
- 激活顺序确定、可复现。
- "整份拒绝"让部署事故立刻可见，不会退化成隐性缺失。

**代价**

- **一个坏插件导致整个平台不可用**。清单里写错一个 `range`，Shell 显示初始化错误，所有插件都不加载。这是刻意选择的 fail-fast，但对多团队并行发布不友好。
- 拓扑排序是同步阻塞的，在 `registerDiscovery` 内完成。清单规模大时（数百插件）会占用主线程，当前规模下可忽略。
- `registerDiscovery` 二次调用时，对已存在的记录只更新 `descriptor` 字段而不重新加载（见 [known-gaps.md](../design/known-gaps.md#gap-c5)）。当前只在 bootstrap 调用一次，未触发。
- 依赖阻止的是**停用**而非启动：要停用被依赖的插件，必须先停依赖它的插件。`deactivatePlugin` 会检查活跃依赖方并抛 `DEPENDENCY_BLOCKED`。

## 重新评估条件

- 插件数量增长到"一个坏插件拖垮全站"不可接受：应引入清单分区或降级白名单，把"拒绝整份"变成"拒绝分区"，但需同时定义分区间依赖的语义。
- 需要灰度或按环境差异化加载：当前清单是单一全量快照，无灰度概念。
- 需要热更新清单：必须先解决 `registerDiscovery` 二次调用的版本一致性问题，见 [known-gaps.md](../design/known-gaps.md#gap-c5)。

## 相关

- 实现：`packages/kernel/src/dependencies.ts`、`packages/kernel/src/manifest.ts`、`packages/kernel/src/kernel.ts`（`registerDiscovery`）
- 设计：[lifecycle-and-failure.md](../design/lifecycle-and-failure.md)、[architecture.md](../design/architecture.md)
- 契约细节：[contracts.md](../design/contracts.md)、[compatibility.md](../design/compatibility.md)