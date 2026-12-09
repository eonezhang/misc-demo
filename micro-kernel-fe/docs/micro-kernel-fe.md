# micro-kernel-fe 设计文档

- **工程**：`micro-kernel-fe`（React 19 微内核前端 monorepo）
- **版本基线**：`0.1.0`
- **技术栈**：React 19.3、react-router 7.18、Redux Toolkit 2.15、i18next 25、Module Federation 2.9（`@module-federation/enhanced` + rsbuild 插件）、rsbuild 2.3、Vitest 3.2、Playwright 1.58
- **工具链**：Node ≥ 24、pnpm ≥ 12（workspace + catalog）、TypeScript 7
- **部署形态**：Shell 静态托管 + 各 Remote 独立 origin

本文是**入口与阅读地图**。设计细节按读者拆到 `docs/` 下：为什么这样设计看 `docs/adr/`，运行时语义看 `docs/design/`，怎么写插件看 [plugin-authoring.md](plugin-authoring.md)，怎么发布回滚看 [deployment.md](deployment.md)。

源码与本文不一致时以源码为准；发现偏差应同时修正文档，不要只改代码。**已知的文档与代码偏差集中在 [known-gaps.md](design/known-gaps.md)**，那篇比本文更值得先读。

## 一句话概括

Shell 是唯一宿主，负责治理；插件是独立构建、独立部署的 Module Federation Remote，通过 `PluginDefinition` 契约向 Shell 贡献路由、菜单、Redux slice、RTK Query endpoint 和翻译资源。所有贡献在激活期先入 buffer，校验通过后原子发布；停用是对称撤销。

## 目标与非目标

### 目标

1. **插件独立发版不重发宿主**，回滚插件不动 Shell。
2. **单插件故障不拖垮 Shell 与其他插件**；停用即彻底回收。
3. **受控扩展**：插件能力由宿主显式开放（`PluginContext`），而非拿到全局框架对象。
4. **强隔离**：五层命名空间让多团队并行交付不冲突。
5. **确定性的启动顺序**：依赖拓扑在任何代码加载前解析。

### 非目标

- 不做 JS 沙箱。插件是可信构建产物，信任边界在"清单校验 + origin 白名单"。
- 不做多宿主共享插件。契约面向本 Shell，通用化留待 `KERNEL_API` 演进。
- 不做微前端 CSS 隔离框架。用 Tailwind `source` 隔离 + `[data-plugin]` 作用域约定代替。
- 不支持插件整树接管路由。插件贡献的是组件树内的路由节点。
- 不做灰度发布、按环境差异化加载、清单热更新。

## 全局结构

```mermaid
flowchart TB
    Browser[浏览器]
    Shell[apps/shell :3000<br/>唯一宿主]
    Kernel[packages/kernel<br/>治理内核]
    Contracts[packages/contracts<br/>冻结契约]
    SDK[packages/plugin-sdk<br/>definePlugin + SSOT]
    MF[MF runtime<br/>唯一 createInstance]
    Store[唯一 Store / baseApi / i18n]
    Greeting[plugins/greeting :3001<br/>完整示例]
    Dependent[plugins/fixtures/dependent :3002<br/>依赖 fixture]

    Browser --> Shell
    Shell --> Kernel
    Shell --> MF
    Shell --> Store
    Kernel --> Contracts
    SDK --> Contracts
    MF -->|loadRemote| Greeting
    MF -->|loadRemote| Dependent
    Greeting --> SDK
    Dependent --> SDK
    Greeting -.->|consume shared| Shell
    Dependent -.->|consume shared| Shell
```

```text
apps/shell ──> packages/kernel ──> packages/contracts
    │               └────────────> semver
    ├─────────────> packages/plugin-sdk ──> packages/contracts
    ├─────────────> packages/ui
    └─────────────> @module-federation/enhanced/runtime

plugins/* ──> plugin-sdk + ui + contracts（compileOnly 语义：由 shared 提供）
packages/test-support ──> contracts（仅类型，不依赖 kernel）
```

**端口约定**：Shell `:3000` · greeting `:3001` · dependent `:3002`。

## 文档地图

### 设计文档

| 文档 | 回答的问题 |
| --- | --- |
| [architecture.md](design/architecture.md) | 模块怎么划分、谁不该做什么、kernel 与 Shell 为什么各存一份状态 |
| [contribution-pipeline.md](design/contribution-pipeline.md) | `register()` 之后发生了什么、五类贡献各自的真实落点、停用如何逆序撤销 |
| [lifecycle-and-failure.md](design/lifecycle-and-failure.md) | 8 个状态、每个状态允许什么操作、每种失败留下什么、超时到底取消了没有 |
| [isolation-and-sharing.md](design/isolation-and-sharing.md) | 五层命名空间、MF 单例协商、为什么 `plugin-sdk` 必须共享、已知泄漏点 |
| [known-gaps.md](design/known-gaps.md) | **文档承诺与代码全部偏差：17 条，每一条都有代码证据** |
| [contracts.md](design/contracts.md) | 冻结协议：清单 schema、`PluginDefinition`、五类贡献的格式与命名空间 |
| [compatibility.md](design/compatibility.md) | 三条版本线、`kernelApi` semver 策略、remote name 规则、shared 升级顺序 |
| [plugin-authoring.md](plugin-authoring.md) | 插件开发者的操作手册 |
| [deployment.md](deployment.md) | 构建顺序、产物校验、发布与回滚 |

### 架构决策记录

每篇 ADR 记录一个**结构性**决策：选了什么、否决了什么、代价是什么、什么条件下应该重新评估。

| ADR | 决策 |
| --- | --- |
| [0001](adr/0001-minimal-frozen-contract.md) | `PluginDefinition` 只保留 4 个字段，复杂性下沉到 `PluginContext` |
| [0002](adr/0002-contribution-transaction.md) | 贡献先入 buffer，校验通过后原子发布 |
| [0003](adr/0003-topology-before-code.md) | 依赖拓扑在加载任何代码前解析，失败拒绝整份清单 |
| [0004](adr/0004-manifest-is-untrusted.md) | 发现清单按不可信输入处理，做全量防御性校验 |
| [0005](adr/0005-shared-singleton-by-factory.md) | 共享依赖由宿主注入实例，`lib` 使用工厂语义 |
| [0006](adr/0006-state-key-set-rebuild.md) | 停用靠键集变化重建 state 树，不靠引用比较 |
| [0007](adr/0007-five-layer-namespace.md) | 五层命名空间隔离，取代运行时 CSS 沙箱 |
| [0008](adr/0008-two-level-degradation.md) | 确定性错误走页面，非确定性错误才走错误边界 |

### 面向不同角色

| 角色 | 从这里开始 |
| --- | --- |
| 开发插件 | [plugin-authoring.md](plugin-authoring.md) → [contracts.md](design/contracts.md) → [known-gaps.md](design/known-gaps.md) |
| 维护内核 | [architecture.md](design/architecture.md) → [contribution-pipeline.md](design/contribution-pipeline.md) → [lifecycle-and-failure.md](design/lifecycle-and-failure.md) → ADR |
| 排查故障 | [known-gaps.md](design/known-gaps.md) → [lifecycle-and-failure.md](design/lifecycle-and-failure.md) → [isolation-and-sharing.md](design/isolation-and-sharing.md) |
| 发布运维 | [deployment.md](deployment.md) → [compatibility.md](design/compatibility.md) |
| 评审设计 | `docs/adr/` 全量 |

## 核心概念速查

| 概念 | 含义 |
| --- | --- |
| Shell / Host | 宿主应用，唯一 `createInstance` 位置、唯一 Store、唯一 i18n |
| `/config/plugins.json` | 发现清单（同源、`cache: 'no-store'`），决定加载哪些 remote |
| Remote | 独立构建部署的 MF 容器，唯一暴露 `./plugin` |
| `PluginDefinition` | 4 字段契约：`id` / `version` / `kernelApi` / `activate` |
| `PluginContext` | 插件能看到的全部能力，不含 Router / Store / i18next 实例 |
| 贡献 | 插件通过 `context.<面>.register()` 注册的资源，五类 |
| 激活事务 | buffer → 校验 → 原子发布；失败全量回滚 |
| kernelApi | `PluginContext` 的能力版本（当前 `1.0.0`），插件用 range 声明 |
| remote name | `mkfe-<pluginId>-<version>`，升级即换名 |

## 设计原则

1. **契约先行且极小**：入口 4 个字段，能力全在 `PluginContext`。新增能力是 MINOR，改契约是 MAJOR。
2. **失败在可见性之前**：`activate()` 期间零副作用，校验通过才发布。
3. **静态错误早于动态错误**：依赖、版本、清单问题在任何代码执行前拒绝。
4. **宿主拥有决策权，Shell 拥有实现权**：kernel 决定谁 active，Shell 决定 reducer/endpoint/i18n 怎么挂。
5. **撤销与发布对称**：每个 `publish*` 返回 disposer，逆序执行，单点失败不中断。
6. **命名派生单点**：`globalEndpointName` / `pluginNamespace` / `remoteNameOf` 只能有一处实现。
7. **共享框架，隔离业务**：React / Redux / i18n 是单例；路由 / state / endpoint / 翻译 / 样式是命名空间隔离。

## 当前限制

以下事项不能根据现有代码视为已完成，**详见 [known-gaps.md](design/known-gaps.md)**（那里有代码证据与处置建议）：

1. `pnpm lint` 是空壳，架构边界无机械检查。
2. `navigation.register` 必须写在对应 `routes.register` 之后，否则菜单 URL 静默丢失路径参数（不报错）。
3. `routes` / `navigation` 的 Shell 侧发布是影子路径，真正的数据源在 kernel。
4. `loadConcurrency` 声明未实现，激活是串行（启动耗时与插件数成正比，最坏 N×25 秒）。
5. `navigation.order` 写入但不排序，菜单顺序不可控。
6. `requiredPermissions` 校验类型但不生效。
7. 失败诊断信息（`diagnostic` / `code` / `retryable`）不进入 UI。
8. 激活超时不取消 `activate()`，超时后的副作用无法清理。
9. 停用失败后重试会丢失残留 disposer（静默泄漏）。
10. `HOST_WORKSPACE_LIBS` 硬编码，与 `SHARED_DEPENDENCIES` 不同源，漏改导致静默双实例。
11. `registerDiscovery` 二次调用只换 descriptor 不重载，会谎报版本。
12. 无 JS 沙箱、无 SRI/签名验证、CSS 无强制作用域。
13. 无跨插件契约机制（插件之间不能互相提供扩展点）。
14. 无错误上报，`componentDidCatch` 只 `console.error`。
15. 错误边界只捕获渲染期同步错误，事件处理器与异步逻辑不在保护范围。
16. E2E 只在 Chromium 验证，Firefox / Safari 无任何门禁覆盖。

## 验证基线（2026-12）

| 门禁 | 结果 |
| --- | --- |
| typecheck | 7 包全绿 |
| lint | **空壳，见 known-gaps A1** |
| 单测 | 66 用例（contracts 13 · kernel 27 · plugin-sdk 10 · ui 7 · shell 9） |
| E2E | 17 用例（routing 4 · lifecycle 4 · i18n 2 · resilience 7） |
| 兼容冒烟 | 3 场景（`tooling/scripts/compat-smoke.mjs`） |
| 浏览器实测 | 零 console / page 错误 |

CI：`.github/workflows/ci.yml` —— frozen install → lint → typecheck → unit → build → 产物检查 → Chromium E2E。

> 门禁数量是**用例数**而非通过率。"全绿"的前提是这些用例真的在跑——E2E 需要 `pnpm run build:all` 后的真实产物。

## 附录：错误码

`SCHEMA_INVALID` `URL_REJECTED` `VERSION_INCOMPATIBLE` `DEPENDENCY_MISSING` `DEPENDENCY_CYCLE` `DEPENDENCY_BLOCKED` `MODULE_INVALID` `IDENTITY_MISMATCH` `CONTRIBUTION_INVALID` `CONTRIBUTION_CONFLICT` `ACTIVATION_FAILED` `DEACTIVATION_FAILED` `LOAD_TIMEOUT` `NETWORK` `ABORTED` `UNKNOWN`

其中 `ABORTED` 无任何产生点（死码）。错误码与失败场景的对应见 [lifecycle-and-failure.md](design/lifecycle-and-failure.md#4-失败矩阵)。