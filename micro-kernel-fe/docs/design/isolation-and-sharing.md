# 隔离与共享

- 状态：现行（对应 `0.1.0`）
- 相关：[ADR-0004](../adr/0004-manifest-is-untrusted.md)、[ADR-0005](../adr/0005-shared-singleton-by-factory.md)、[ADR-0006](../adr/0006-state-key-set-rebuild.md)、[ADR-0007](../adr/0007-five-layer-namespace.md)

## 1. 共享什么，隔离什么

一句话：**框架层全部共享，业务层全部隔离。**

| 共享（singleton，宿主实例） | 隔离（插件命名空间） |
| --- | --- |
| React / React DOM | 路由（`/plugins/<id>/**`） |
| React Router | Redux slice（`plugins.<id>.<slice>`） |
| Redux / RTK / RTK Query | RTK endpoint（`mk<Id>_*`） |
| i18next / react-i18next | i18n 资源（`plugin:<id>`） |
| `contracts` / `plugin-sdk` / `ui` | CSS（`[data-plugin]`） |
| 唯一 store、唯一 baseApi、唯一 i18n 实例 | 插件的 JS 模块状态 |

这个划分的依据是：**插件必须能与宿主协作**（共享 store 才能 dispatch，共享 i18n 才能被 Shell 导航翻译），但**插件之间不应互相看见**。

## 2. 共享依赖的注入链路

```text
pnpm-workspace.yaml catalog  ── 版本声明的唯一来源
        │
        ▼
packages/plugin-sdk/src/federation.ts
  SHARED_DEPENDENCIES = { react, react-dom, react-router, redux, ... }
        │
        ├──► apps/shell/rsbuild.config.ts ──► pluginModuleFederation({ shared: [] })
        │       （Shell 的构建期 shared 是空数组，什么都不导出）
        │
        └──► plugins/*/rsbuild.config.ts ──► toSharedConfig() ──► pluginModuleFederation({ shared })
                （Remote 声明自己 consume 什么、要什么版本）
```

**注意不对称**：Shell 的 `rsbuild.config.ts` 里 `shared: []`，构建期不声明任何 shared。真正注入发生在**运行时**：

```ts
// apps/shell/src/federation/runtime.ts
const instance = createInstance({
  name: hostName,
  remotes: [],
  shared: buildHostShared(),   // ← 这里
});
```

`buildHostShared()` 组装两类条目：

| 来源 | 内容 | 版本 |
| --- | --- | --- |
| `SHARED_MODULE_VERSIONS` / `SHARED_MODULE_INSTANCES` | 外部依赖（react 等）的静态 import 实例 | 真实安装版本 |
| `HOST_WORKSPACE_LIBS`（**硬编码**） | `contracts` / `plugin-sdk` / `ui` | 固定 `'0.1.0'` |

两者都是 `lib: () => instance` 工厂形式，`scope: 'default'`，`singleton: true`。

**`HOST_WORKSPACE_LIBS` 不从 `SHARED_DEPENDENCIES` 派生**。新增 workspace 包需要手动在此处加一行，否则该包在插件侧不会被当作 singleton——插件会打包自己的副本，导致模块级状态不共享。见 [known-gaps.md](known-gaps.md#gap-d1)。

## 3. 为什么 `plugin-sdk` 必须是 singleton

这是最不直观但最必要的一条。`packages/plugin-sdk/src/api.ts` 里有一个模块级可变注册表：

```ts
const endpointHooksRegistry = new Map<string, EndpointHooks>();

export function registerEndpointHooks(name, hooks) { endpointHooksRegistry.set(name, hooks); }
export function getEndpointHooks(name) { return endpointHooksRegistry.get(name) ?? null; }
```

数据流是：

```text
宿主侧                                 插件侧
registerPluginApi()                    useGreetingQuery()
  → baseApi.injectEndpoints()            → getEndpointHooks('mkGreeting_greeting')
  → registerEndpointHooks(name, hooks)     ← 必须读到宿主写入的值
```

如果 `plugin-sdk` 被打包进两个 bundle（宿主一份、插件一份），就是两个独立的 `Map`，插件的 `getEndpointHooks` 永远返回 `null`，`useGreetingQuery` 恒为 `{ isLoading: false }`——请求根本不发。

**症状极难定位**：没有报错，页面只是空白或显示"加载中"永不结束。

因此 `@micro-kernel-fe/plugin-sdk` 必须出现在：
1. `SHARED_DEPENDENCIES`（Remote 构建时声明 consume）
2. `HOST_WORKSPACE_LIBS`（宿主注入实例）

**漏掉任何一处都会静默失效。** 这是本项目最脆弱的耦合点。

同理失效的有：`contracts`（`PluginError` 的 `instanceof` 判断、`isPluginDefinition`）、`ui`（`PluginErrorBoundary` 的 `instanceof` 无关，但 React 元素类型需要一致）。

## 4. 五层命名空间的强制点

| 层 | 规则 | 谁强制 | 强制时机 | 能否绕过 |
| --- | --- | --- | --- | --- |
| 路由 | `/plugins/<id>/**`，path 相对 | `ContributionTransaction.bufferRoutes` → `isValidRelativePath` | 激活期 | 否 |
| Redux | `plugins.<id>.<slice>` | `ReducerRegistry.registerPluginReducer` 的挂载位置 | 激活期 | 否（插件拿不到 store） |
| RTK | `mk<Id>_<name>` / `plugin:<id>:<tag>` / `/api/plugins/<id>/**` | `globalEndpointName` / `globalTag` / `pluginApiBasePath` | 激活期 | 否（SDK 派生，插件不直接拼） |
| i18n | `plugin:<id>` | `pluginNamespace` + `registerPluginI18nResources` | 激活期 | 否 |
| CSS | `[data-plugin='<id>']` | **无强制** | — | **是** |

前四层的强制是结构性的：插件的 `register()` 只接收"本地名"，全局名由宿主派生。插件想污染别人的命名空间，必须伪造 `pluginId`——而 `pluginId` 来自清单，不是插件自己声明的。

**CSS 是唯一的例外**：`[data-plugin]` 只是文档约定。插件写 `h1 { color: red }` 会全局生效。`plugins/greeting/src/styles.css` 的注释说"禁止裸元素选择器"，但没有工具检查。

**Tailwind 的构建期边界**部分补偿了这一点：Remote 用 `source(none)` + 精确 `@source`，只扫描自己列出的文件，且不引入 preflight。但这是"限定生成范围"，不是"限定生效范围"——生成的 `.text-red-500` 仍然是全局类名。

## 5. RTK Query 的特殊性：endpoint 不可逆

`baseApi.injectEndpoints` **没有逆操作**。停用插件时无法真正移除 endpoint 定义。

当前策略（`api-registry.ts`）：

```ts
// 停用
cleanupPluginCache(pluginId);          // 按 tag 清缓存
for (const name of injectedNames) unregisterEndpointHooks(name);   // 注销 hooks

// 重新激活
if (injected.has(name)) {
  // 复用已存在的 endpoint 定义，仅重新注册 hooks
  registerEndpointHooks(name, { useQuery: ..., initiate: ... });
  return;
}
```

因此：

- `injected` Map 里的元数据**永不清除**（注释明确："只清理缓存数据，不删除 `injected` 元数据——endpoint 定义不可逆"）。
- 停用后 endpoint 仍存在于 `baseApi.endpoints` 中，只是 hooks 被注销，插件组件拿不到。
- 缓存清理用 `invalidateTags`（标记失效）而非物理删除。真正清除依赖 `keepUnusedDataFor`（插件上限 300 秒，`Math.min(x, 300)`）。

**风险**：两个插件用同一全局名（`<pluginId>` 不同则不可能，因为前缀含 pluginId）不会冲突。但**同名插件重新部署不同版本**时，`injected.has(name)` 命中后复用旧 endpoint 定义——如果新旧版本的 `path` 不同，会继续用旧 path。当前版本升级用新 remote name，但 `pluginId` 不变，所以这个风险是真实存在的。

## 6. i18n 的加载时机

```text
插件激活
  → publishI18n
  → registerPluginI18nResources
  → i18next.addResourceBundle(locale, 'plugin:<id>', bundle, true, true)
     ↑ 所有 locale 一次性全加（不按当前语言过滤）
```

`deep: true` / `overwrite: true` 两个参数的含义：嵌套对象合并、同 key 覆盖。

**与文档的差异**：`contracts.md` §3.5 写"当前语言与 fallback（en）在激活前加载；语言切换按需加载 active namespaces"，实现是**激活时加载全部 locale 的全部资源**，没有按需加载逻辑。`ensureNamespaceLoaded` 存在但无生产调用。

好处是切换语言无需异步等待；代价是插件多语言资源多时，激活阶段的内存与解析开销全量付出。

## 7. CSS 边界的具体做法

**Shell**（`apps/shell/src/styles.css`）：

```css
@import "tailwindcss" source(".");
@import "@micro-kernel-fe/ui/tokens.css";
```

`source(".")` 让 Tailwind 扫描整个 Shell 目录。**Shell 独占 preflight**（`tailwindcss` 完整导入包含 preflight）。

**Remote**（`plugins/greeting/src/styles.css`）：

```css
@import "tailwindcss/theme.css" source(none);
@import "tailwindcss/utilities.css" source(none);

@source "./pages/greeting-page.tsx";
@source "./pages/history-page.tsx";
@source "./pages/detail-page.tsx";

[data-plugin='greeting'] .greeting-card {
  border-radius: var(--mkfe-radius-md, 8px);
}
```

三重限制：
1. `source(none)` ——不自动扫描任何文件。
2. 显式 `@source` ——逐文件列出。
3. 不导入 preflight ——避免重复 reset。

**代价**：新增页面文件忘记加 `@source`，该文件的类名不会生成。症状是"样式突然没了"，且没有任何警告。

**tokens 共享**：`packages/ui/tokens.css` 定义 `--mkfe-*` 变量，Shell 导入一次全局生效。插件样式通过 `var(--mkfe-*, fallback)` 使用，带 fallback 是因为插件理论上可能在无 Shell tokens 的环境下渲染（测试）。

## 8. 已知泄漏点

| 泄漏 | 后果 | 严重性 |
| --- | --- | --- |
| 无 JS 沙箱 | 插件可读写 `window`、`document`、localStorage、cookie | 设计接受（可信插件） |
| CSS 无强制作用域 | 插件可污染全局样式 | 中，靠约定 |
| `__FEDERATION__` 全局态 | 多 runtime 实例会互相干扰 | 低（唯一 createInstance 位置） |
| `HOST_WORKSPACE_LIBS` 硬编码 | 新增 workspace 包漏加 → 静默双实例 | **高**，无检测 |
| endpoint 不可逆 | 版本升级可能复用旧 path | 中，稀有路径 |
| i18n 全量加载 | 内存开销与激活延迟 | 低 |
| `already-injected` 复用 | 同名 endpoint 新版本定义被忽略 | 中 |

最后补充一条不属于"隔离"但属于"共享"的：**`session` 是只读快照**。`PluginContext.session` 由 `kernel.options.session.get()` 在**激活时刻**取值并克隆成普通对象（`{ userId, displayName, permissions, hasPermission }`）。此后 `session.get()` 变化不会反映到已激活插件的 `context.session` 上。

这意味着：用户登录后权限变化，已激活插件看到的仍是旧权限。Shell 侧的 `hasPermission`（`router.tsx` 与 `shell-frame.tsx`）是每次渲染现取的，所以**导航与路由的权限判断是新的，插件内部的权限判断是旧的**。这个不一致没有任何机制调和。

## 相关

- [ADR-0005](../adr/0005-shared-singleton-by-factory.md) `lib` 工厂语义
- [ADR-0006](../adr/0006-state-key-set-rebuild.md) state 回收
- [ADR-0007](../adr/0007-five-layer-namespace.md) 为什么不做运行时沙箱
- [known-gaps.md](known-gaps.md#gap-d1) workspace 包硬编码
- [compatibility.md](compatibility.md) 版本策略