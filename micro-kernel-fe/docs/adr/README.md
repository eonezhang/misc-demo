# 架构决策记录

本目录记录 micro-kernel-fe 的**结构性决策**。每条 ADR 只回答四件事：

1. 决定了什么。
2. 否决了哪些备选，为什么。
3. 这个选择的代价与限制。
4. 在什么条件下应当重新评估。

ADR 一旦写定不再修改。实现变更时新增 ADR 并标注 `Status: superseded by ADR-XXXX`，保留旧的推理链——被否决的备选往往比结论更有参考价值。

## 索引

| ADR | 决策 | 状态 |
| --- | --- | --- |
| [0001](0001-minimal-frozen-contract.md) | `PluginDefinition` 只保留 4 个字段，复杂性全部下沉到 `PluginContext` | accepted |
| [0002](0002-contribution-transaction.md) | 贡献先入 buffer，校验通过后原子发布 | accepted |
| [0003](0003-topology-before-code.md) | 依赖拓扑在加载任何 Remote 代码之前解析，失败拒绝整份清单 | accepted |
| [0004](0004-manifest-is-untrusted.md) | 发现清单按不可信输入处理，做全量防御性校验 | accepted |
| [0005](0005-shared-singleton-by-factory.md) | 共享依赖由宿主注入实例，`lib` 使用工厂语义 | accepted |
| [0006](0006-state-key-set-rebuild.md) | 停用靠键集变化重建 state 树，不靠引用比较 | accepted |
| [0007](0007-five-layer-namespace.md) | 五层命名空间隔离，取代运行时 CSS 沙箱 | accepted |
| [0008](0008-two-level-degradation.md) | 确定性错误走页面，非确定性错误才走错误边界 | accepted |

## 与其他文档的关系

- ADR 记录**为什么**。
- [`docs/design/`](../design/) 记录**现在的行为是什么**，并链接到相关 ADR。
- [`known-gaps.md`](../design/known-gaps.md) 记录**文档承诺与代码事实的偏差**——ADR 里的理想与实现之间的距离集中在这里。
- Backlog 式清单目前不存在；未实现能力直接写进 `known-gaps.md`，避免两处维护。

三者冲突时：代码 > `docs/design/` > ADR（ADR 描述的是决策时刻的推理，实现可能已经演进）。

## 编号说明

编号按"决策依赖顺序"而非时间顺序排列。0001 定义契约面，0002 定义契约如何生效，0003–0004 定义生效前的守门规则，0005–0008 定义生效后的隔离与降级。新增 ADR 从 0009 继续。

原 [micro-kernel-fe.md](../micro-kernel-fe.md) 中的 D1–D8 与此处 0001–0008 一一对应，编号顺序一致。