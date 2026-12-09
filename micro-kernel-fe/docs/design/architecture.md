# 架构与模块边界

- 状态：现行（对应 `0.1.0`）
- 相关：[ADR-0001](../adr/0001-minimal-frozen-contract.md)、[ADR-0005](../adr/0005-shared-singleton-by-factory.md)、[ADR-0007](../adr/0007-five-layer-namespace.md)

## 1. 分层结构

```text
apps/shell ──────────► packages/kernel ──────────► packages/contracts
    │                       │
    │                       └──────────────────► semver
    │
    ├──────────────────► packages/plugin-sdk ───► packages/contracts
    ├──────────────────► packages/ui
    └──────────────────► @module-federation/enhanced/runtime

plugins/greeting ─────► packages/plugin-sdk + packages/ui + packages/contracts
plugins/fixtures/dependent ──► 同上（并声明依赖 greeting）

packages/test-support ──► packages/contracts（仅类型，不依赖 kernel）
```

依赖方向单向。三条关键约束：

- **`contracts` 零运行时依赖**——它会被 Remote 打包，任何依赖都会进入每个插件产物。
- **`kernel` 不认识 React / Redux / i18next**——宿主框架细节留在 `apps/shell`。kernel 只通过三个注入端口（`ModuleLoader` / `ContributionPublisher` / `KernelSessionProvider`）与外界交互。
- **`plugin-sdk` 不依赖 `kernel` 或 `apps/shell`**——插件作者只能看到 SDK 与 contracts。

## 2. 模块职责

| 包 | 职责 | 不应承担 |
| --- | --- | --- |
| `contracts` | 类型（`PluginDefinition` / `PluginContext` / 五类贡献）、纯校验函数、`PluginError` | 任何运行时依赖；任何副作用 |
| `kernel` | 状态机、激活事务、依赖拓扑、清单校验、快照订阅；`ModuleLoader` 端口 | React / Redux / i18n；DOM 访问 |
| `plugin-sdk` | `definePlugin`、`createPluginSlice`、`definePluginApi`、`definePluginRoute`、i18n 辅助、`SHARED_DEPENDENCIES` SSOT | 隐式获取全局实例；任何宿主实现细节 |
| `ui` | 宿主共享组件（`ShellLayout` / `PluginErrorBoundary` / `AppFrame`）与设计 tokens | 状态逻辑；数据获取 |
| `test-support` | fake loader、descriptor 工厂、贡献录制器 | 依赖 `kernel`（用本地结构类型避免环） |
| `apps/shell` | 组合根、Router、Store、i18n、MF runtime、错误边界装配 | 可复用业务逻辑 |
| `plugins/*` | 独立部署的业务插件 | 平台能力 |

### 2.1 contracts

`packages/contracts/src/` 五个文件，职责清晰分离：

| 文件 | 内容 |
| --- | --- |
| `discovery.ts` | `PluginDiscovery` / `PluginDescriptor` / `DISCOVERY_SCHEMA_VERSION` / `KERNEL_API_VERSION` / ID 与 semver 的粗校验 |
| `plugin.ts` | `PluginDefinition` / `PluginContext` / `ModuleLoader` / `isPluginDefinition` |
| `contributions.ts` | 五类贡献的输入类型、`ContributionBatch`、校验纯函数 |
| `lifecycle.ts` | `PluginState` / `ActivePluginView` / `ResolvedRoute` / `ResolvedNavigationItem` / `KernelSnapshot` |
| `errors.ts` | `PluginError` / `PluginErrorCode` / `PluginPhase` / `toPluginError` |

**校验分两处是刻意的**：`discovery.ts` 只做格式粗校验（正则），`kernel/manifest.ts` 做需要 semver 库和 URL 归一化的精确校验。这样 `contracts` 不需要引入 `semver`，保住零依赖。

### 2.2 kernel

| 文件 | 职责 | 行数量级 |
| --- | --- | --- |
| `kernel.ts` | `MicroKernel`：注册、加载、激活、停用、快照、订阅、操作串行队列 | ~650 |
| `manifest.ts` | 清单校验与 entry URL 规范化 | ~260 |
| `dependencies.ts` | 依赖校验 + Kahn 拓扑排序 + 活跃依赖方查找 | ~90 |
| `contributions.ts` | `ContributionTransaction` + `rollbackDisposers` | ~260 |
| `module-federation.ts` | MF 适配器（`ModuleLoader` 实现）+ `remoteNameOf` | ~100 |

`kernel.ts` 是唯一的"有状态"文件，其余四个都是纯函数或单次调用的工具。这个划分让 `manifest` / `dependencies` / `contributions` 可以脱离 kernel 单独测试。

**三个注入端口**定义了 kernel 与外界的全部边界：

```ts
interface KernelOptions {
  loader: ModuleLoader;              // 怎么加载代码
  publisher: ContributionPublisher;  // 贡献发布到哪里
  session: KernelSessionProvider;    // 当前用户与权限
  logger: KernelLogger;
  loadConcurrency?: number;          // 声明但未实现，见 known-gaps
  loadTimeoutMs?: number;            // 默认 10_000
  activateTimeoutMs?: number;        // 默认 15_000
}
```

kernel 不知道 MF、不知道 React、不知道谁是 Shell。`apps/shell` 提供实现，`test-support` 提供 fake。

### 2.3 plugin-sdk

面向插件作者的全部 API。除 `definePlugin` 之外，其余辅助函数只做**命名派生与类型收窄**，不含运行时逻辑：

| 导出 | 作用 |
| --- | --- |
| `definePlugin` | 恒等包装，把 `activate` 的返回值规范成 Promise |
| `createPluginSlice` | `createSlice` 包装，name 固定为 `plugin/<sliceName>` |
| `definePluginApi` | 校验 endpoint 名与路径格式 |
| `globalEndpointName` / `globalTag` / `pluginApiBasePath` | 命名派生（宿主与插件必须得到相同结果） |
| `registerEndpointHooks` / `getEndpointHooks` | 模块级注册表（靠 MF singleton 跨 bundle 共享） |
| `usePluginTranslation` | `useTranslation` 绑定插件 namespace |
| `SHARED_DEPENDENCIES` | shared 配置 SSOT |

`endpointHooksRegistry` 是模块级 `Map`。它能在插件侧读到宿主写入的值，前提是 `@micro-kernel-fe/plugin-sdk` 是 MF singleton——见 [ADR-0005](../adr/0005-shared-singleton-by-factory.md)。

### 2.4 apps/shell

组合根与所有宿主框架细节：

```text
main.tsx
  └ bootstrap.ts ─────► 部署配置 → session → i18n → MF runtime → kernel → 清单 → 激活
       ├ plugin-context.ts ──► ContributionPublisher 实现
       │    ├ store/reducer-registry.ts  → Redux
       │    ├ store/api-registry.ts      → RTK Query
       │    └ i18n/resource-registry.ts  → i18next
       ├ federation/runtime.ts ──► 唯一 createInstance 位置
       └ federation/shared-modules.ts ──► 宿主实例收集
```

UI 层：`router.tsx`（静态路由表）→ `shell-frame.tsx`（导航派生）→ `plugin-outlet.tsx`（插件内路由 + 错误边界）。

## 3. 运行时对象图

```mermaid
classDiagram
    direction TB

    class MicroKernel {
        -records Map~string,PluginRecord~
        -opQueue Promise
        -snapshotCache KernelSnapshot
        +registerDiscovery(raw, opts) {revision, order}
        +activatePlugin(id) Promise
        +deactivatePlugin(id) Promise
        +retryPlugin(id) Promise
        +snapshot() KernelSnapshot
        +view(id) ActivePluginView
        +activeViews() ActivePluginView[]
        +subscribe(listener) unsubscribe
        +dispose() void
    }

    class PluginRecord {
        descriptor PluginDescriptor
        state PluginState
        definition PluginDefinition
        cleanup PluginCleanup
        disposers Disposer[]
        error PluginError
        generation number
        abortController AbortController
    }

    class ContributionTransaction {
        -routes ResolvedRoute[]
        -navigation ResolvedNavigationItem[]
        -batch ContributionBatch
        -disposers Disposer[]
        -committed boolean
        +bufferRoutes(routes)
        +bufferNavigation(items)
        +bufferState(batch)
        +bufferI18n(resources)
        +commit() {disposers}
    }

    class ContributionPublisher {
        <<interface>>
        +publishRoutes(id, routes) Disposer
        +publishNavigation(id, nav) Disposer
        +publishState(id, batch) Disposer
        +publishApi(id, batch) Disposer
        +publishI18n(id, resources) Disposer
    }

    class ModuleLoader {
        <<interface>>
        +load(descriptor, opts) Promise~PluginDefinition~
    }

    class PluginContext {
        <<interface>>
        pluginId string
        kernelApi string
        signal AbortSignal
        session PluginSessionView
        logger PluginLogger
        routes RouteContributionApi
        navigation NavigationContributionApi
        state StateContributionApi
        api ApiContributionApi
        i18n I18nContributionApi
    }

    MicroKernel "1" *-- "0..*" PluginRecord
    MicroKernel --> ContributionTransaction : 每次激活新建
    MicroKernel --> ContributionPublisher : 注入
    MicroKernel --> ModuleLoader : 注入
    ContributionTransaction --> ContributionPublisher : commit 时调用
    PluginRecord --> PluginContext : createContext 生成
```

**重要不对称**：`PluginRecord` 上的 `viewRoutes` / `viewNavigation` 是运行时动态附加的属性（通过类型断言访问），不在接口声明里。`activeViews()` 与 `view()` 读的就是这两个字段。这是实现简化，代价是类型安全靠断言维持。

## 4. 并发模型

**单线程 + 操作串行队列。**

```ts
private enqueue<T>(operation: () => Promise<T>): Promise<T> {
  const run = this.opQueue.then(operation, operation);
  this.opQueue = run.then(() => undefined, () => undefined);
  return run;
}
```

- `activatePlugin` / `deactivatePlugin` 都过 `enqueue`，因此**不存在两个插件同时激活**。前一个失败不阻断后一个（`.then(operation, operation)` 两个参数都执行）。
- `retryPlugin` **不过队列**：它先同步改状态再调 `activatePlugin`（后者过队列）。这意味着 `retryPlugin` 与并发中的 `deactivatePlugin` 存在竞态窗口，靠 `generation` 兜底。
- **迟到结果丢弃**：每次状态转换 `generation++`，异步操作返回后比对 `record.generation !== generation` 则丢弃（`activatePlugin` 第 210、224 行）。`dispose()` 也对所有记录 `generation++` 并 `abort()`。
- `snapshotCache` 在 `emit()` 时置 `null`，未变化时 `snapshot()` 返回同一引用——`useSyncExternalStore` 要求这个稳定性，否则无限重渲染。
- `loadWithDedup` 用 `inFlightLoads` 做同插件加载去重。注意注释说"失败的 Promise 不进入长期缓存"，但 `finally` 是在 Promise 完成时才删除，所以**并发期间成功与失败都会被共享**。

**未使用的并发声明**：`loadConcurrency` 有字段、有注释，但全仓无读取点。`bootstrap.ts` 的 `activateAll` 是 `for await` 串行。见 [known-gaps.md](known-gaps.md#gap-a3)。

## 5. 两份状态：kernel 与 Shell

这是最容易误解的地方：**同一个事实被存了两份**。

| 事实 | kernel 侧 | Shell 侧 |
| --- | --- | --- |
| 插件是否 active | `PluginRecord.state === 'active'` | `KernelSnapshot.entries[].state` |
| 路由表 | `PluginRecord.viewRoutes` | `PublishedRoutesState.routes`（**无生产消费者**） |
| 菜单 | `PluginRecord.viewNavigation` | `PublishedRoutesState.navigation`（**无生产消费者**） |
| Redux reducer | 无 | `ReducerRegistry.pluginReducerMap` |
| RTK endpoint | 无 | `api-registry` 的 `injected` Map |
| i18n 资源 | 无 | i18next 的 resource bundle |

规则是：**kernel 拥有生命周期决策权，Shell 拥有资源实现权**。

`state` / `api` / `i18n` 三类贡献只有 Shell 侧有副本，撤销只在 Shell 侧发生（返回的 disposer 被 kernel 保存并调用）。`routes` / `navigation` 两类有 Shell 侧副本但无人读——真正的数据源是 kernel 的 `viewRoutes` / `viewNavigation`。

**这意味着 `PublishedRoutesState` 是冗余结构。** 它随激活写入、随停用删除，但不影响任何渲染结果。保留它可能是为了插件间查询路由，但当前无此功能。

## 6. 边界纪律

内核维护者应遵守：

1. **不把框架细节带进 kernel**。需要 React/Redux/i18n 的能力，通过新增端口（接口）注入，不在 kernel 内 import。
2. **port 而非依赖**。`kernel` 的 package.json 只有 `contracts` 与 `semver` 两个依赖。这条边界允许 kernel 单测用 fake loader 在 Node 环境跑（`packages/kernel/vitest.config.ts` 使用 node 环境）。
3. **契约变更是 MAJOR 变更**。`contracts` 的任何类型改动都会影响所有已部署插件，必须按 [compatibility.md](compatibility.md) 判断版本级别。
4. **`test-support` 不依赖 `kernel`**。用本地结构类型（`ContributionPublisher` / `Disposer`）保持结构兼容而不建立包依赖，避免 `kernel 测试 → test-support → kernel` 的环。
5. **命名派生只有一处**。`globalEndpointName` / `pluginNamespace` / `remoteNameOf` 这类函数必须由单点导出，宿主与插件都调用它。任何一处在别处重新实现，都会造成两侧不一致。

> 注意：上述第 4、5 条靠代码评审维持，没有机械检查。原文档声称 `pnpm lint` 会校验依赖方向，实际不存在——见 [known-gaps.md](known-gaps.md#gap-a1)。

## 相关

- [ADR-0001](../adr/0001-minimal-frozen-contract.md) 极小契约面
- [ADR-0005](../adr/0005-shared-singleton-by-factory.md) 共享依赖注入
- [contribution-pipeline.md](contribution-pipeline.md) 五类贡献的完整流程
- [isolation-and-sharing.md](isolation-and-sharing.md) 命名空间与共享机制
- [known-gaps.md](known-gaps.md) 本文与实际实现的偏差清单