# 共享依赖由宿主注入实例，`lib` 使用工厂语义

Status: accepted

## 背景

Module Federation 的 shared 机制有一个容易误用的地方：宿主向 runtime 注册共享模块时，要传的不是模块对象，而是一个**工厂函数**。

```ts
// 正确
shared: { react: { lib: () => React, version: '19.3.1', shareConfig: {...} } }

// 错误——看起来更自然
shared: { react: { lib: React, version: '19.3.1', shareConfig: {...} } }
```

MF runtime 的 consume 安装流程会在需要时才调用 `lib()` 取工厂结果。如果传了模块对象本身，调用时会得到 `TypeError: t is not a function`。

**这个错误会被掩盖，而不是暴露。** webpack/rspack 会缓存执行到一半的空 exports，后续 `factory()` 静默返回空对象。表现为"页面能渲染但所有 hook 报错"或"React 是 undefined"，且堆栈指向插件代码而非 shared 配置。

同时还有第二层问题：shared 配置必须**单点定义**。Shell 与每个 Remote 各自声明 shared 版本，迟早会出现版本漂移——某次只升级了 Shell 的 `requiredVersion`，Remote 仍在声明旧范围，协商失败后 Remote 下载自己的副本，双实例 hook 异常。

## 决策

**1. SSOT**：`SHARED_DEPENDENCIES`（`packages/plugin-sdk/src/federation.ts`）是唯一 shared 配置源。Shell 与所有 Remote 的 bundler 配置都从 `@micro-kernel-fe/plugin-sdk/federation` 导入同一份定义。

**2. 宿主注入真实实例**：Shell 静态 import react / react-dom / redux / RTK / i18next 等，通过 `SHARED_MODULE_INSTANCES` 收集，再由 `buildHostShared` 以 `lib: () => instance` 形式注册进 default scope。

**3. workspace 包也走 shared**：`@micro-kernel-fe/contracts`、`/plugin-sdk`、`/ui` 同样是 singleton，宿主持有它们的实例（`HOST_WORKSPACE_LIBS`）。这保证插件与宿主用的是同一份 `plugin-sdk`——`getEndpointHooks` 的注册表靠这个共享才能跨 bundle 生效。

**4. 全部 singleton + 非严格版本**：`singleton: true`、`strictVersion: false`。版本不满足时回退下载而非直接失败。

实现：`apps/shell/src/federation/runtime.ts`、`apps/shell/src/federation/shared-modules.ts`、`packages/plugin-sdk/src/federation.ts`。

## 否决的备选

**`lib` 直接传模块对象**：见背景。错误被缓存掩盖，排查成本极高。这是本项目实际踩过的坑，写进 ADR 是为了防止"看起来更简洁"的写法被重新引入。

**各 Remote 各自声明 shared**：版本必然漂移。SSOT 的收益随 Remote 数量线性增长。

**用 `strictVersion: true`**：Remote 的 `requiredVersion` 与宿主不匹配时直接报错。但 workspace 包的 `requiredVersion: '*'` 与外部依赖的范围策略不同，严格模式会让"宿主升级 react 小版本"变成"所有 Remote 立即不可用"，与"插件发版不重发宿主"的约束冲突。

**Remote 保留私有 fallback**（非 singleton）：双实例问题——两个 React 实例导致 hooks 报错、Context 不穿透、`instanceof` 失效。对于状态库和 UI 框架这是致命的。

**不做 shared，每个 Remote 打全量依赖**：产物体积暴涨（每个 Remote 都带一份 React）

**让 Remote 直接 import 宿主模块路径**（绕过 shared）：构建时无法解析，运行时会拿不到。

## 后果

**收益**

- 全平台只有一个 React / Redux / i18next 实例，hooks、Context、`instanceof` 全部正常。
- `plugin-sdk` 的模块级注册表（`endpointHooksRegistry`）是跨 bundle 单例，插件的 `getEndpointHooks` 能读到宿主 `registerEndpointHooks` 的结果。
- Remote 产物不含重复依赖，体积可控。
- 版本策略集中在一处，升级是单点修改。

**代价**

- **`SHARED_DEPENDENCIES` 与 `HOST_WORKSPACE_LIBS` 不是同一份数据源**。前者是 SSOT，后者是手写的三个 workspace 包条目。新增 workspace 包需要两处都改，漏改会导致该包在插件侧被当作独立副本。见 [known-gaps.md](../design/known-gaps.md#gap-d1)。
- `strictVersion: false` 意味着版本不匹配时静默回退下载，问题被推迟到运行时（双实例症状）而非构建时。
- 升级 shared 依赖必须**全量重建**所有 Remote 与 Shell，不能只重建改动的部分。见 [deployment.md](../deployment.md)。
- MF runtime 的全局态（`__FEDERATION__`）不可隔离，只能靠"唯一 `createInstance` 位置"约束。

## 重新评估条件

- 需要按插件差异化 shared 版本（某插件必须用新 React 而其他不能跟进）：singleton 假设失效，需要重新设计隔离模型。
- 出现多个宿主共享同一批 Remote（多宿主场景）：SSOT 需要从"本仓库"上升到"跨仓库协议"，remote name 规则也要重新考虑。
- MF 支持更好的版本协商策略（例如可观测的 fallback 警告）：应把 `strictVersion` 的策略改为按依赖类型分级。

## 相关

- 实现：`apps/shell/src/federation/runtime.ts`、`packages/plugin-sdk/src/federation.ts`、`packages/plugin-sdk/src/api.ts`（`endpointHooksRegistry`）
- 设计：[isolation-and-sharing.md](../design/isolation-and-sharing.md)
- 兼容策略：[compatibility.md](../design/compatibility.md)