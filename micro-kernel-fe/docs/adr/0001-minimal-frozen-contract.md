# 极小契约面：`PluginDefinition` 只有 4 个字段

Status: accepted

## 背景

插件与宿主之间的入口契约有两种常见做法：

1. **厚契约**：`PluginDefinition` 直接描述插件的一切——路由表、菜单、slice、endpoints、翻译资源、依赖、权限、初始化钩子都作为字段。
2. **薄契约**：入口只声明身份和一个激活函数，其余能力通过激活时注入的上下文对象提供。

选择影响的是**未来所有破坏性变更的面**。字段越多，每次演进都要考虑这些字段的兼容性；字段越少，演进可以完全放在上下文的增量扩展上。

本项目的第一约束是"插件发版不重发宿主"（见 [README](../../README.md)）。这意味着宿主升级必须能兼容已经部署在 CDN 上的旧插件产物——旧产物不会重新构建，只会被新宿主加载。厚契约在这个约束下会不断累积兼容分支。

## 决策

`PluginDefinition` 固定为 4 个字段：

```ts
interface PluginDefinition {
  id: string;
  version: string;
  kernelApi: string;
  activate(context: PluginContext): MaybeAsync<PluginCleanup | void>;
}
```

- 前三个字段是**身份**，用于与清单比对（`IDENTITY_MISMATCH`）。
- `activate` 是唯一行为入口，返回可选的清理函数。
- 一切能力通过 `PluginContext` 提供：`pluginId` / `kernelApi` / `signal` / `session` / `logger` / `routes` / `navigation` / `state` / `api` / `i18n`。

`PluginContext` 同时也是**白名单**：不含 Router 实例、Redux Store 实例、i18next 实例、MF runtime 实例，也没有任何 service locator。插件只能通过五个受限注册器表达意图，不能持有宿主框架对象。

实现：`packages/contracts/src/plugin.ts`。`isPluginDefinition` 在 `activate` 之前做结构检查（只查 `typeof`，不执行插件代码），失败即 `MODULE_INVALID`。

## 否决的备选

**厚契约（字段即能力）**：任何新增贡献类型都要改 `PluginDefinition`，而 `PluginDefinition` 是冻结协议——改动等于 MAJOR 升级，等于所有已部署插件必须重建。与"插件发版不重发宿主"的约束直接冲突。

**传裸对象 / service locator（`context.get('store')`）**：插件能拿到全局框架实例，等于放弃能力边界。此后宿主无法在不破坏插件的前提下更换状态库、路由库或 i18n 实现。

**activate 传入多个位置参数**（`activate(routes, state, logger, signal)`）：新增能力必须改函数签名，同样是破坏性变更；且参数顺序成为隐式契约。

**插件导出类 / 实例而非普通对象**：需要宿主与插件共享类定义，在 MF 场景下会导致跨 bundle 的 `instanceof` 失效（双实例问题，见 [ADR-0005](0005-shared-singleton-by-factory.md)）。普通对象加结构性检查不受此影响。

## 后果

**收益**

- 破坏性变更面 = 4 个字段 + `PluginContext` 内已有成员的签名。新增可选能力是纯 MINOR 变更。
- 宿主可以先发布新能力，插件后采用；未采用的插件完全不受影响。
- `isPluginDefinition` 能在执行任何插件代码前拒绝畸形产物，把"模块坏了"与"模块代码有问题"区分开。

**代价**

- 插件作者拿不到框架对象，遇到能力缺口时无法自救，只能等宿主扩展上下文。这是刻意的摩擦，但它把"插件需要什么"变成了宿主侧的显式决策。
- 上下文对象是单一入口，任何成员重命名都是破坏性变更——把破坏性变更从"多个字段"收敛到"一个对象"，但没有消除。
- `kernelApi` 的 semver 语义需要人工判断（新增可选能力算 MINOR，改变语义算 MAJOR）。见 [compatibility.md](../design/compatibility.md)。

## 重新评估条件

- 出现必须由插件在**激活之前**提供的信息（例如宿主需要在加载代码前知道插件要什么权限才能决定是否加载）：说明当前"先加载后激活"的顺序需要前置探测阶段，应新增 ADR 而不是往 `PluginDefinition` 加字段。
- 需要跨插件的契约（一个插件向另一个插件提供扩展点）：当前完全没有机制，`PluginContext` 里的任何注册器都不解决这个问题。这属于新的契约层，见 [known-gaps.md](../design/known-gaps.md)。
- `PluginContext` 成员数量使得"插件到底用了哪些能力"无法从上下文形状推断：说明该引入能力分组或显式声明。

## 相关

- 实现：`packages/contracts/src/plugin.ts`、`packages/plugin-sdk/src/define-plugin.ts`
- 设计：[contribution-pipeline.md](../design/contribution-pipeline.md)、[architecture.md](../design/architecture.md)
- 契约细节：[contracts.md](../design/contracts.md)