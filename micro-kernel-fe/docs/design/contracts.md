# 冻结契约：清单、插件模块与五类贡献

- 状态：现行（对应 `0.1.0`）
- 相关：[ADR-0001](../adr/0001-minimal-frozen-contract.md)、[ADR-0004](../adr/0004-manifest-is-untrusted.md)、[ADR-0007](../adr/0007-five-layer-namespace.md)

本文是插件与 Shell 之间的**冻结协议**。实现见 `packages/contracts`（类型 + schema 校验）与 `packages/kernel`（运行时执行）。

本文描述"契约承诺什么"。契约承诺与代码事实不一致的地方，逐条记录在 [known-gaps.md](known-gaps.md)，本文对应位置也会就地标注。

## 1. 发现清单（PluginDiscovery）

Shell 同源 `/config/plugins.json`，`cache: 'no-store'`：

```jsonc
{
  "schemaVersion": 1,
  "revision": "local-dev-001",          // registry 原子版本；回滚 = 指回旧 revision
  "plugins": [
    {
      "id": "greeting",                  // ^[a-z0-9-]+$
      "version": "1.0.0",                // semver
      "kernelApi": "^1.0.0",             // semver range；不满足 → 拒绝整份清单
      "entry": "http://localhost:3001/mf-manifest.json",  // 完整 URL，origin 须在 trustedOrigins
      "dependencies": [                  // 可选
        { "id": "greeting", "range": "^1.0.0" }
      ],
      "requiredPermissions": ["plugin.greeting.read"],    // 可选，当前不生效
      "enabled": true                     // 可选，默认 true
    }
  ]
}
```

### 1.1 校验规则

`packages/kernel/src/manifest.ts` 逐项执行，任一失败即**整份清单拒绝**：

| 检查 | 失败错误码 |
| --- | --- |
| `schemaVersion === DISCOVERY_SCHEMA_VERSION` | `SCHEMA_INVALID` |
| `id` 匹配 `^[a-z0-9-]+$`，全局唯一 | `SCHEMA_INVALID` |
| `version` 是合法 semver | `SCHEMA_INVALID` |
| `kernelApi` 是合法 range，且 `satisfies(KERNEL_API_VERSION, range)` | `VERSION_INCOMPATIBLE` |
| `entry` 通过 9 项 URL 防御检查 | `URL_REJECTED` |
| 依赖 `id` 存在、`range` 满足、无环 | `DEPENDENCY_MISSING` / `DEPENDENCY_CYCLE` |

### 1.2 `entry` 的 9 项防御检查

`validateEntryUrl` 拒绝以下情况（详见 [ADR-0004](../adr/0004-manifest-is-untrusted.md)）：

1. 含反斜杠 `\`
2. 以 `//` 开头（协议相对）
3. 编码路径穿越（`%2e%2e` 等）
4. `new URL()` 无法解析
5. 协议非 `http:` / `https:`
6. 含 userinfo（`user:pass@`）
7. 路径含 `..`
8. origin 不在 `trustedOrigins` 且不同源
9. 不以 `mf-manifest.json` 结尾

> **为什么这么严**：能改 `/config/plugins.json` 的人，等价于能在宿主页面执行任意 JS。这是本系统最高的权限点。

## 2. 插件模块（PluginModule）

Remote 唯一暴露 `./plugin`，运行时加载键 `mkfe-<pluginId>-<version>/plugin`。

默认导出 `PluginDefinition`——**4 个字段，不多不少**：

```ts
interface PluginDefinition {
  id: string;            // 必须与清单一致（身份校验，防错配）
  version: string;       // 必须与清单一致
  kernelApi: string;
  activate(context: PluginContext): MaybeAsync<PluginCleanup | void>;
}

type MaybeAsync<T> = T | Promise<T>;
type PluginCleanup = () => MaybeAsync<void>;
```

身份不一致 → `IDENTITY_MISMATCH`，拒绝激活。校验发生在 `activate()` **之前**。

## 3. PluginContext（受限贡献面）

```text
pluginId / kernelApi / signal(AbortSignal) / session(只读快照) / logger
routes / navigation / state / api / i18n    —— 五个贡献注册器
```

**不暴露**：Router、整个 Store、i18next 实例、MF 实例、任意 service locator。

这是 [ADR-0001](../adr/0001-minimal-frozen-contract.md) 的核心：契约面极小，能力通过显式白名单开放。代价是插件作者拿不到框架对象，遇到能力缺口时无法自救。

### 3.1 routes

```ts
context.routes.register({ id: 'root', path: 'home', component, permission? });
```

- 全局路由 ID = `pluginId:routeId`；**冲突拒绝激活**（`CONTRIBUTION_CONFLICT`）
- `path` 相对（无前导 `/`，禁 `..` / `//` / 反斜杠），由 `isValidRelativePath` 校验
- URL 派生为 `/plugins/<pluginId>/<path>`，**派生而不参与校验**

### 3.2 navigation

```ts
context.navigation.register({ routeId: 'root', labelKey: 'nav.greeting', order?: 100, permission? });
```

- `routeId` 必须引用**同插件同批**已注册路由，否则 `CONTRIBUTION_INVALID`
- **必须在对应 `routes.register` 之后调用**（硬性约束，见下方警告）
- `url` 由路由 `path` 派生（`/plugins/<id>/<path>`），不从 `routeId` 拼接——保证菜单链接与真实路由永远一致
- `labelKey` 在 `plugin:<pluginId>` namespace 下查找
- `permission` 为空则始终显示；否则由 Shell 每次渲染现取 `session` 判断

> **注册顺序是强制的**。`navigationUrlFor` 在 `navigation.register()` 被调用**的那一刻**就去查已注册的 routes；找不到就把 `routeId` 当作 path 拼进 URL。
>
> ```ts
> // ✅ 正确
> context.routes.register({ id: 'detail', path: 'detail/:name', component: Detail });
> context.navigation.register({ routeId: 'detail', labelKey: 'nav.detail' });
> // → /plugins/x/detail/:name
>
> // ❌ 静默错误：不报错、不告警
> context.navigation.register({ routeId: 'detail', labelKey: 'nav.detail' });
> context.routes.register({ id: 'detail', path: 'detail/:name', component: Detail });
> // → /plugins/x/detail（丢了 /:name）
> ```
>
> `bufferNavigation` 的校验拦不住这种情况——它检查时 routes 确实已经存在（只是晚于 navigation）。见 [known-gaps.md](known-gaps.md#gap-b5)。

> **`order` 当前不生效**。字段被写入 `PluginRecord.viewNavigation`（默认值 100），但 `shell-frame.tsx` 组装菜单时不排序。实际顺序 = `activeViews()` 的插件 ID 字典序 + 插件内注册顺序。见 [known-gaps.md](known-gaps.md#gap-b1)。

### 3.3 state（Redux）

```ts
context.state.register({ sliceName: 'greetings', slice: createPluginSlice(...) });
```

- 挂载点 `plugins.<pluginId>.<sliceName>`，由 `ReducerRegistry` 强制
- 停用 → `replaceReducer` 删除 reducer 与对应 state 子树
- 需要 `slice.reducer` 是函数，否则 `registerPluginState` 直接抛错

### 3.4 api（RTK Query）

```ts
context.api.register({ id: 'greeting-api', factory: definePluginApi({ ... }) });
```

- endpoint 全局名 `mk<PascalPluginId>_<name>`，由 `globalEndpointName` 派生
- tag `plugin:<pluginId>:<tag>`，由 `globalTag` 派生
- URL 前缀 `/api/plugins/<pluginId>/**`（`baseApi.baseUrl = '/api'` + `pluginApiBasePath` 返回 `/plugins/<id>`）
- 注入冲突 → `overrideExisting: 'throw'`
- `keepUnusedDataFor` 上限 300 秒，超过则 `definePluginApi` 抛错
- 停用 → **撤销 endpoint 访问**（注销 hooks）+ 按 tag 清缓存

> **endpoint 定义不可逆**。`baseApi.injectEndpoints` 没有逆操作，`injected` Map 永不清除。停用后 endpoint 仍存在于 `baseApi.endpoints`，只是插件拿不到 hooks。见 [isolation-and-sharing.md](isolation-and-sharing.md#5-rtk-query-的特殊性endpoint-不可逆)。

### 3.5 i18n

```ts
context.i18n.register({ resources: { en: {...}, 'zh-CN': {...} } });
```

- namespace 固定 `plugin:<pluginId>`，由 `pluginNamespace` 派生
- 停用删除该 namespace 的全部 resource bundle
- 资源以 `deep: true` / `overwrite: true` 合并

> **实际加载时机**：激活时**一次性加载全部 locale 的全部资源**，没有按需加载。`ensureNamespaceLoaded` 存在但无生产调用。
>
> 好处是切换语言无需异步等待；代价是插件多语言资源多时，激活阶段的内存与解析开销全量付出。

## 4. 生命周期状态机

```text
registered → loading → loaded → activating → active
active → deactivating → inactive
任一阶段失败 → failed { phase, code, cause }
```

| 语义 | 实现 |
| --- | --- |
| 操作串行 | 全局 `opQueue`，`retryPlugin` 是唯一例外（不过队列） |
| 防迟到覆盖 | 每次状态转换前 `generation++`，三处检查丢弃 |
| 同插件并发加载 | 共享 in-flight Promise；失败不进长期缓存 |
| 激活事务 | buffer → 校验 → 原子发布（routes → state → api → navigation → i18n） |
| 失败回滚 | 逆序执行已发布 disposer，`AggregateError` 聚合 |
| 停用守卫 | 有活跃依赖方时拒绝，错误码 **`DEPENDENCY_BLOCKED`** |
| 清理失败 | 保留 `failed` 与剩余 disposer，可重试 |

状态转移的完整矩阵、每状态允许的操作、11 行失败矩阵见 [lifecycle-and-failure.md](lifecycle-and-failure.md)。

## 5. 错误归一化

所有错误归一为：

```ts
PluginError {
  pluginId, phase, code, message, retryable, diagnostic, cause
}
```

- `diagnostic` 形如 `MKFE-<code>-<id>`，供运维定位
- `toSafeSummary()` 产出 `[MKFE-CODE-XXX] plugin "x" failed at phase (CODE)`
- 加载 / 网络 / 超时类标 `retryable: true`

> **设计意图与当前实现有距离**：注释说"UI 只显示安全摘要与诊断 ID"，但 `PluginUnavailablePage` 只渲染 `pluginId`，`toSafeSummary()` 无调用点。用户无法区分"没部署"、"加载失败"、"已停用"。见 [known-gaps.md](known-gaps.md#gap-c2)。

## 6. SemVer 策略

| 项 | 规则 |
| --- | --- |
| `KERNEL_API_VERSION` | 当前 `1.0.0`，代表 `PluginContext` 能力集 |
| 新增可选字段 / 能力 | MINOR |
| 破坏 `PluginContext` 签名、移除能力 | MAJOR |
| 插件声明 | 必须用 range（如 `^1.0.0`），禁止精确版本 |
| 校验时机 | 执行 Remote 代码**之前**，不满足拒绝整份清单 |
| 版本升级 | 新 remote name（`mkfe-<id>-<newVersion>`）+ 新部署；旧资产保留 N-1 |

版本策略的完整推导与升级路径见 [compatibility.md](compatibility.md)。

## 7. 命名空间总表

五层的完整强制点分析见 [ADR-0007](../adr/0007-five-layer-namespace.md) 与 [isolation-and-sharing.md](isolation-and-sharing.md#4-五层命名空间的强制点)。

| 资源 | 命名空间 | 派生函数 |
| --- | --- | --- |
| 路由 URL | `/plugins/<pluginId>/**` | `createContext` 内直接拼 |
| 全局路由 ID | `pluginId:routeId` | 同上 |
| Redux slice | `plugins.<pluginId>.<sliceName>` | `ReducerRegistry` |
| RTK endpoint | `mk<PascalPluginId>_<name>` | `globalEndpointName` |
| RTK tag | `plugin:<pluginId>:<tag>` | `globalTag` |
| API URL | `/api/plugins/<pluginId>/**` | `pluginApiBasePath` + `baseUrl` |
| i18n namespace | `plugin:<pluginId>` | `pluginNamespace` |
| CSS 根 | `[data-plugin='<pluginId>']` | **无强制，靠约定** |
| Remote name | `mkfe-<pluginId>-<version>` | `remoteNameOf` |

## 相关

- [architecture.md](architecture.md) 模块职责与边界纪律
- [contribution-pipeline.md](contribution-pipeline.md) 五类贡献在 Shell 侧的真实落点
- [lifecycle-and-failure.md](lifecycle-and-failure.md) 状态矩阵与失败矩阵
- [isolation-and-sharing.md](isolation-and-sharing.md) 共享依赖与五层强制点
- [known-gaps.md](known-gaps.md) 本文承诺与代码事实的全部偏差
- [compatibility.md](compatibility.md) 版本兼容与升级路径