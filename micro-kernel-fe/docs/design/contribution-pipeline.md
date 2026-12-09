# 贡献流水线：从 `register()` 到可见

- 状态：现行（对应 `0.1.0`）
- 相关：[ADR-0002](../adr/0002-contribution-transaction.md)、[ADR-0006](../adr/0006-state-key-set-rebuild.md)、[ADR-0007](../adr/0007-five-layer-namespace.md)

## 1. 两阶段：buffer 与 commit

插件在 `activate()` 中调用 `context.<面>.register(...)`。这些调用**不产生任何副作用**，只写进本次激活的事务对象。

```text
┌─ activate(context) 执行期 ─────────────────────────────────────┐
│                                                                │
│  context.routes.register(r)      → resolvedRoutes.push(...)    │
│  context.navigation.register(n)  → resolvedNavigation.push(...)│
│  context.state.register(s)       → stateBuffer.batch.state     │
│  context.api.register(a)         → stateBuffer.batch.api       │
│  context.i18n.register(i)        → stateBuffer.batch.i18n      │
│                                                                │
│  宿主可见性：零                                                 │
└────────────────────────────┬───────────────────────────────────┘
                             │ activate 返回
                             ▼
┌─ 校验与提交 ───────────────────────────────────────────────────┐
│  transaction.bufferRoutes(resolvedRoutes)                      │
│  transaction.bufferNavigation(resolvedNavigation)              │
│  transaction.bufferState(stateBuffer.batch)                    │
│  transaction.bufferI18n(stateBuffer.batch.i18n.resources)      │
│  transaction.commit()                                          │
└────────────────────────────────────────────────────────────────┘
```

注意分工：`routes` / `navigation` 在 `createContext` 里被**就地解析**成 `ResolvedRoute` / `ResolvedNavigationItem`（补上 `pluginId`、全局 ID、派生 URL），另一部分走 `stateBuffer.batch`。两类数据结构不同，所以走两条路径进事务。

## 2. 校验规则逐项

### 2.1 路由（`bufferRoutes`）

| 检查 | 失败码 | 说明 |
| --- | --- | --- |
| 全局 ID `pluginId:routeId` 未被占用 | `CONTRIBUTION_CONFLICT` | 与已有插件的 `viewRoutes` 比对，也检查本批内重复 |
| `isValidRelativePath(path)` | `CONTRIBUTION_INVALID` | 非空、非 `/`、不含 `..`/`\`/空白，且匹配 `^(?!\/)(?!.*\/\/)[a-zA-Z0-9/_-][a-zA-Z0-9/_:.-]*$` |
| `permission` 格式（若提供） | `CONTRIBUTION_INVALID` | 走 `isValidLabelKey`：≤128 字符，`[a-zA-Z0-9._/-]+` |

`ResolvedRoute.url` 在 `createContext` 中派生为 `/plugins/${pluginId}/${route.path}`，**不参与校验**。

### 2.2 导航（`bufferNavigation`）

| 检查 | 失败码 | 说明 |
| --- | --- | --- |
| `routeId` 格式 + `labelKey` 格式 | `CONTRIBUTION_INVALID` | `isValidNavigation` |
| `routeId` 引用的路由存在 | `CONTRIBUTION_INVALID` | 只在 **本批** `this.routes` 内查找，不跨插件、不跨批次 |
| `permission` 格式 | `CONTRIBUTION_INVALID` | 同上 |

**关键约束**：导航必须引用**同一插件同一批次**已注册的路由。插件不能给别的插件的路由加菜单项，也不能引用上次激活残留的路由。这个限制使 `navigationUrlFor` 的回退分支（找不到路由时用 `routeId` 当 path）在正常路径上不可达——只在路由被跳过（`component` 为 null）时才可能触发。

### 2.3 状态（`bufferState`）

| 检查 | 失败码 |
| --- | --- |
| `sliceName` 匹配 `^[a-z][a-z0-9-]*$` | `CONTRIBUTION_INVALID` |
| 本批内 slice 名不重复 | `CONTRIBUTION_CONFLICT` |
| 与已有批次 slice 名不重复 | `CONTRIBUTION_CONFLICT` |

注意第二项是**补丁**：源码注释写明"validateBatch 只检查旧批次，此处补全新批次内部检测"。即历史上曾有两次 state 注册的机会，现在 `i18n.register` 会**覆盖**前值（`batch.i18n = resources`，不是合并），而 `state.register` / `api.register` 是累加。

### 2.4 i18n（`bufferI18n`）

只检查 `isValidI18nResources`：顶层是对象非 null，每个 locale 的值是普通对象（非数组、非 null）。

**不做 key 层校验**：`labelKey` 是否在资源里存在，不检查。缺失的 key 到渲染期由 i18next 回退为 key 本身（`returnEmptyString: false`）。

### 2.5 API（无独立校验入口）

`api` 的校验在 `bufferState` 里合并处理（`api: [...this.batch.api, ...batch.api]`），实际校验发生在 Shell 侧 `registerPluginApi`：

```ts
if (!bundle || !Array.isArray(bundle.endpoints)) {
  throw new Error(`plugin ${pluginId} api contribution "${contribution.id}" has invalid factory`);
}
```

这是**普通 `Error` 而非 `PluginError`**，会被 `commit` 的 catch 包成 `ACTIVATION_FAILED`。

## 3. 提交顺序与理由

```ts
publish(publisher.publishRoutes(...));      // 1
publish(publisher.publishState(...));       // 2
publish(publisher.publishApi(...));         // 3
publish(publisher.publishNavigation(...));  // 4
publish(publisher.publishI18n(...));        // 5
```

| 顺序 | 理由 |
| --- | --- |
| routes 最先 | 导航 URL 依赖路由 path（虽然实际由 `createContext` 提前派生，但语义顺序如此） |
| state 早于 api | endpoint hooks 被调用时组件已在渲染，可能需要 store |
| api 早于 navigation | 菜单项出现后用户立即点击，页面需要 endpoint 可用 |
| i18n 最后 | 前面所有注册都不读翻译；菜单标签的翻译在**渲染时**才查，不在注册时 |

`commit` 只允许调用一次，重复调用抛 `CONTRIBUTION_CONFLICT: transaction already committed`。

**发布失败的回滚**：

```ts
} catch (error) {
  await rollbackDisposers(published, this.descriptor.id, this.logger);
  throw toActivationError(error, this.descriptor.id);
}
```

`rollbackDisposers` 从 `published.length - 1` 逆序遍历，单个 disposer 抛错**不中断**循环，多个错误聚合成 `AggregateError`。最终返回 `PluginError`（码为 `DEACTIVATION_FAILED`）或 `null`。

`commit` 抛出的错误被 `toActivationError` 规范化：若已是 `PluginError` 原样返回，否则包装成 `ACTIVATION_FAILED`。

## 4. 各贡献面的真实落点

这是最容易误解的部分。五类贡献在 Shell 侧的实际归宿并不对称：

| 贡献 | Shell 侧落点 | disposer 做了什么 | 是否影响渲染 |
| --- | --- | --- | --- |
| routes | `PublishedRoutesState.routes` (Map) | `map.delete(pluginId)` | **否** |
| navigation | `PublishedRoutesState.navigation` (Map) | `map.delete(pluginId)` | **否** |
| state | `ReducerRegistry.pluginReducerMap` | `replaceReducer` 移除 | 是 |
| api | `baseApi.injectEndpoints` + `injected` Map + hooks 注册表 | 清缓存 + 注销 hooks | 是 |
| i18n | i18next resource bundle | `removeResourceBundle` | 是 |

**routes / navigation 是影子路径。** 真正的数据源是 kernel 的 `viewRoutes` / `viewNavigation`：

```text
菜单渲染：kernel.activeViews() → view.navigation → navItems
插件内路由：kernel.view(pluginId) → view.routes → useRoutes()
```

`PublishedRoutesState` 随激活写入、随停用删除，但**没有任何生产代码读取它**（`apps/shell` 内除 `plugin-context.ts` 自身与 `bootstrap.ts` 的透传外无消费者）。详见 [known-gaps.md](known-gaps.md#gap-a2)。

**为什么内核侧仍然记录 viewRoutes**：`collectRouteIds` 用它做跨插件的路由 ID 冲突检测（激活插件 B 时要知道 A 占了哪些 ID）。所以 kernel 侧的副本有实际用途，Shell 侧的没有。

## 5. 停用：逆序撤销

```text
record.state = 'deactivating'
record.abortController?.abort()        ← 先掐断插件发起的异步（fetch/timer）
rollbackDisposers(record.disposers)    ← 逆序执行五类 disposer
await record.cleanup?.()               ← 再调插件自己的 cleanup
```

**顺序理由**：先 `abort` 让插件的进行中请求失败退出，避免它们在 cleanup 期间继续写状态。`rollbackDisposers` 早于 `cleanup`，因为 disposer 是宿主侧资源（reducer/endpoint/i18n），plugin cleanup 是插件侧资源（定时器、订阅）——宿主资源应该先撤，否则插件 cleanup 期间可能仍在 dispatch。

`rollbackDisposers` 的失败处理：

```ts
const rollbackError = await rollbackDisposers(record.disposers, pluginId, logger);
try { if (cleanup) await cleanup(); }
catch (error) { record.error = ...DEACTIVATION_FAILED; record.error.retryable = true; }

if (rollbackError) {
  record.error = rollbackError;
  record.error.retryable = true;
  record.state = 'failed';   // 不是 inactive
  throw rollbackError;
}
```

**插件 cleanup 失败不阻断停用**（只记录 error 并继续到 `inactive`），但**disposer 失败会让插件停在 `failed`**，因为它可能仍持有宿主资源。这个不对称是刻意的。

## 6. 幂等与重入

**重复激活**：`if (record.state === 'active') return;` —— 直接返回，不重新加载，不重新发布。

**激活中的并发激活**：`state === 'activating' || state === 'loading'` → 抛 `CONTRIBUTION_CONFLICT: concurrent operation rejected`。但因为有 `opQueue` 串行化，实际到达这个分支的情况是「前一次激活抛错后状态停在 loading/activating」——正常并发会被队列排队而非拒绝。

**加载去重**：`inFlightLoads` 保证同一插件同时只发一次 `loader.load`。两个并发的 `activatePlugin` 会分别入队，第二次执行时第一次可能已完成——所以去重主要服务于「激活失败后立刻重试」与「reconcile 期间与新激活重叠」两种情形。

**重复停用**：`state === 'inactive'` → 直接返回。`active` 与 `failed` 之外的状态抛 `CONTRIBUTION_CONFLICT`。

**重试**：`retryPlugin` 要求 `state === 'failed'`，把状态改回 `inactive` 再调 `activatePlugin`。它**不重置** `record.disposers`——如果停用路径停在 `failed`（disposer 失败），这些 disposer 仍在数组里，重新激活会覆盖它们（`record.disposers = applied.disposers`），旧 disposer 从此丢失。见 [known-gaps.md](known-gaps.md#gap-c7)。

## 7. 新增一类贡献的检查清单

要加第六类贡献（例如「插件可以注册全局设置项」），需要动这些地方：

1. **contracts**：在 `contributions.ts` 加输入类型与校验函数；在 `ContributionBatch` 加字段；在 `emptyContributionBatch` 初始化。
2. **contracts/plugin.ts**：在 `PluginContext` 加一个 `xxx: XxxContributionApi` 字段。
3. **kernel/contributions.ts**：`ContributionPublisher` 加 `publishXxx`；`ContributionTransaction` 加 `bufferXxx`；在 `commit` 中安排发布位置（决定失败回滚的影响面）。
4. **kernel/kernel.ts**：`createContext` 加 `xxx` 实现（写入 buffer）；`runActivation` 中把 buffer 交给事务。
5. **apps/shell**：`plugin-context.ts` 实现 `publishXxx` 并返回 disposer；若是新子系统，还需新增 registry 文件。
6. **plugin-sdk**：若插件侧需要辅助函数（如 `definePluginXxx`），在此新增并导出。
7. **文档与测试**：`contracts.md` 的命名空间总表、`failure-recovery`/`lifecycle-and-failure` 的失败场景、`ContributionTransaction` 的单测。

第 3 步的发布顺序需要单独论证：它决定了失败时"哪些已经可见"。当前顺序的共同原则是**副作用轻的在前，依赖别人的在后**。

## 相关

- [ADR-0002](../adr/0002-contribution-transaction.md) 为什么必须先 buffer
- [ADR-0006](../adr/0006-state-key-set-rebuild.md) 停用如何真正删除 state
- [architecture.md](architecture.md#5-两份状态kernel-与-shell) kernel 与 Shell 的两份状态
- [known-gaps.md](known-gaps.md) 影子路径与重试丢失 disposer