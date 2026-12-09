# 架构决策记录

本目录记录 micro-kernel 的**结构性决策**。每条 ADR 只回答四件事：

1. 决定了什么。
2. 否决了哪些备选，为什么。
3. 这个选择的代价与限制。
4. 在什么条件下应当重新评估。

ADR 一旦写定不再修改。实现变更时新增 ADR 并标注 `Status: superseded by ADR-XXXX`，保留旧的推理链——被否决的备选往往比结论更有参考价值。

## 索引

| ADR | 决策 | 状态 |
| --- | --- | --- |
| [0001](0001-pf4j-with-owned-spring-bridge.md) | 用 PF4J 本体，自行桥接 Spring，不引入 `pf4j-spring` | accepted |
| [0002](0002-per-plugin-spring-child-context.md) | 每插件一个 Spring 子 `ApplicationContext` | accepted |
| [0003](0003-kernel-first-classloading-compileOnly.md) | 内核优先类加载 + 平台依赖 `compileOnly` | accepted（策略待显式化） |
| [0004](0004-reversible-contribution-protocol.md) | 可逆贡献协议 | accepted |
| [0005](0005-three-phase-stop-and-drain-order.md) | 停止分三阶段，扩展准入最后关闭 | accepted |
| [0006](0006-failed-is-not-unserviceable.md) | `FAILED` 是诊断状态，不代表停止服务 | accepted |
| [0007](0007-plugin-schema-by-sha256.md) | 插件 schema 由 SHA-256 派生 | accepted |
| [0008](0008-forward-only-migration.md) | 数据库迁移只向前 | accepted |
| [0009](0009-deny-by-default-plugin-endpoints.md) | 插件端点默认拒绝，必须显式声明策略 | accepted |
| [0010](0010-single-node-first.md) | 第一阶段单节点，不为集群化提前付费 | accepted |

## 与其他文档的关系

- ADR 记录**为什么**。
- [`docs/design/`](../design/) 记录**现在的行为是什么**，并链接到相关 ADR。
- [Backlog](../../backlog/2026-12-01-spring-boot-pf4j-microkernel.md) 记录**还没做到的**。

三者冲突时：代码 > `docs/design/` > ADR（ADR 描述的是决策时刻的推理，实现可能已经演进）。