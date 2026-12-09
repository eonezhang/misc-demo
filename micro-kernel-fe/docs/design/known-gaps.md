# 已知缺口：文档承诺与代码事实的偏差

- 状态：现行（对应 `0.1.0`）
- 相关：[ADR 索引](../adr/README.md)、[architecture.md](architecture.md)

本文集中记录**代码与文档/注释/工装不一致**的地方。每一条都附有代码证据与建议处置。

分四类：

- **A 类：工装或机制不存在但被声称存在**——最容易误导维护者，优先级最高。
- **B 类：声明了但未生效**（字段、参数、配置项）——覆盖范围小于表面。
- **C 类：语义与文档不符**——行为与描述有实质差异。
- **D 类：共享机制的不对称**——同一份事实存在两处独立维护的副本。

未修复的代码不动，只如实记录。修复时删除对应条目。

---

## A 类：声称存在但不存在

<a id="gap-a1"></a>
### A1. lint 门禁是空壳

**声称**：

- `README.md` 命令表："`pnpm run lint` | ESLint（含包依赖边界规则）"
- `docs/micro-kernel-fe.md` §3（原版）："`pnpm lint` 的依赖边界规则校验 import 方向"
- `.github/workflows/ci.yml`：独立 step `Lint（依赖边界）`

**事实**：

```bash
$ grep -rn '"lint"' packages/*/package.json apps/*/package.json plugins/*/package.json
packages/contracts/package.json:12:   "lint": "echo \"lint contracts via root\""
packages/kernel/package.json:13:      "lint": "echo \"lint kernel via root\""
...（其余 6 个包同样）

$ find . -name "eslint*" -not -path "*/node_modules/*"
（无结果）
```

`eslint@^9.40.0` 与 `eslint-plugin-react-hooks@^6.1.1` 躺在 `pnpm-workspace.yaml` 的 catalog 里，但没有任何 `eslint.config.js` / `.eslintrc`，也没有任何包真正调用 eslint。

**影响**：

- CI 的 Lint step 恒绿，不提供任何保护。
- [architecture.md](architecture.md#6-边界纪律) 列出的 5 条边界纪律（不 import 框架、port 而非依赖、test-support 不依赖 kernel、命名派生单点）**全部靠人工评审维持**，没有任何机械检查。
- `contracts` 的"零运行时依赖"约束无检测——任何人加一个 `import semver` 都不会被发现，而它会让每个插件产物变大。

**建议处置**：补 `eslint.config.js` 并至少实现两条规则：`no-restricted-imports`（contracts 禁 runtime 依赖、kernel 禁 React/Redux/i18next）、`import/no-restricted-paths`（test-support 禁 import kernel）。或者把 CI 的 Lint step 与 README 的声明一起删掉，诚实标注"依赖边界靠评审"。

---

<a id="gap-a2"></a>
### A2. routes 与 navigation 是影子路径

**声称**：

- 原版 D2："原子发布（一次性挂 router/store/api/i18n）"
- `contracts.md` §3.1（旧版）："URL 派生为 `/plugins/<pluginId>/<path>`"
- `ContributionPublisher` 接口有 `publishRoutes` / `publishNavigation` 并返回 disposer

**事实**：

```ts
// apps/shell/src/app/plugin-context.ts
publishRoutes(pluginId, routes) {
  state.routes.set(pluginId, [...routes]);
  return () => { state.routes.delete(pluginId); };
}
```

`PublishedRoutesState` 的两个 Map 在 `apps/shell` 内的消费者只有它自己与 `bootstrap.ts` 的透传：

```bash
$ grep -rn "published.routes\|published.navigation" apps/  # 无结果
```

真正的数据源在 kernel 侧：

```text
菜单：  kernel.activeViews() → view.navigation
路由：  kernel.view(id) → view.routes → useRoutes()（plugin-outlet.tsx）
```

Shell 的路由表是静态的：`router.tsx` 只有 `{ path: 'plugins/:pluginId/*', element: <PluginOutlet/> }`。

**影响**：

- `publishRoutes` / `publishNavigation` 的 disposer 虽被调用，但对渲染无影响。
- 五类贡献的"对称撤销"其实只有三类是真撤销。`contribution-pipeline.md` §4 有完整对照表。
- 这个冗余结构让人误以为"路由表是动态维护的"，实际是 kernel 状态驱动渲染。

**建议处置**：二选一。（a）删除 `PublishedRoutesState`，`publishRoutes`/`publishNavigation` 返回 `undefined`，文档改为"路由与菜单由 kernel 视图驱动"；（b）真正让 Shell 从 `PublishedRoutesState` 读，这需要路由表变成动态生成。

---

<a id="gap-a3"></a>
### A3. `loadConcurrency` 声明未实现，且激活是串行

**声称**：

```ts
// packages/kernel/src/kernel.ts:32
/** 并发加载上限。 */
loadConcurrency?: number;
```

```ts
// apps/shell/src/app/bootstrap.ts:70
// 6. 按序激活（有限并发；依赖顺序已由 kernel 校验）
```

原版 §5.1 同样写"有限并发"。

**事实**：

```bash
$ grep -rn "loadConcurrency" --include=*.ts .
packages/kernel/src/kernel.ts:33:  loadConcurrency?: number;   # 仅声明
（无其他读取点，测试中也没有）
```

```ts
async function activateAll(kernel: MicroKernel, order: string[]): Promise<void> {
  for (const pluginId of order) {
    await kernel.activatePlugin(pluginId);   // 严格串行
  }
}
```

**影响**：

- 启动耗时 = Σ(每个插件的加载 + 激活时间)。配合 `loadTimeoutMs = 10s` + `activateTimeoutMs = 15s`，N 个插件的理论最坏启动时间是 `N × 25 秒`。3 个插件 = 75 秒。
- `opQueue` 本身也是全局串行队列，即使 `activateAll` 改成并发发起，kernel 内部仍会排队。真正的并发需要同时改 `enqueue` 的粒度（按 pluginId 分队列）。
- `deployment.md` 的本地验证说"打开首页 → 插件导航出现"，未提启动时延的量级。

**建议处置**：短期删掉 `loadConcurrency` 字段与"有限并发"注释，改为"串行激活，启动耗时与插件数成正比"。长期若需要并发，必须同时改 `opQueue` 的分片策略。

---

## B 类：声明了但未生效

<a id="gap-b1"></a>
### B1. `navigation.order` 从不参与排序

**声称**：

```ts
// packages/contracts/src/contributions.ts:24
/** 排序权重，越小越靠前。 */
order?: number;
```

`contracts.md` §3.2 与 [plugin-authoring.md](../plugin-authoring.md) 的示例都用了 `order: 10` / `order: 20`。

> 两处文档现已就地标注“`order` 不生效”，本条保留作为代码侧待办。

**事实**：

```bash
$ grep -rn "\.order" --include=*.ts --include=*.tsx apps/ packages/ | grep -v test
packages/kernel/src/kernel.ts:592:  order: item.order ?? 100,   # 只写入
```

`shell-frame.tsx` 组装 `navItems` 时直接遍历，无 `sort`：

```tsx
for (const view of props.kernel.activeViews()) {
  for (const item of view.navigation) {
    navItems.push({ ... });
  }
}
```

**实际菜单顺序** = `activeViews()` 的插件 ID 字典序 + 插件内注册顺序。`greeting` 的 `home(10)` 在 `history(20)` 之前是巧合——因为它们在 `activate` 里就是这么注册的。

**影响**：跨插件的菜单排序完全不可控。若插件 `aaa` 想要排到最后，没有手段。文档承诺的"排序权重"是假的。

**建议处置**：在 `shell-frame.tsx` 的 `navItems` 组装后加一次 `sort((a, b) => a.order - b.order)`（需把 `order` 传进 `NavItem`）。约 5 行改动。

---

<a id="gap-b2"></a>
### B2. `requiredPermissions` 是纯装饰

**声称**：

```ts
// packages/contracts/src/discovery.ts:36
/** 可选：插件要求的权限（仅 UI 展示控制，服务端另行鉴权）。 */
requiredPermissions?: string[];
```

**事实**：

```bash
$ grep -rn "requiredPermissions" --include=*.ts --include=*.tsx .
packages/test-support/src/index.ts:42       # 测试工厂透传
packages/kernel/src/manifest.ts:170-204     # 仅校验类型（字符串数组、非空字符串）
packages/contracts/src/discovery.ts:37      # 类型声明
```

**没有任何地方消费它**。既不做"权限不足则不加载"的判定，也不做"UI 展示"。

真正生效的权限是插件自己贡献的 `route.permission` 与 `navigation.permission`。

**影响**：清单里写 `requiredPermissions` 完全无效果，会让部署者误以为配了权限控制。

**建议处置**：要么在 `activatePlugin` 前加一道检查（`session` 缺权限则跳过并置 `failed` 或新状态），要么从 schema 中移除该字段。

---

<a id="gap-b3"></a>
### B3. 三个 `onXxxActivated` 回调是死参数

**声称**：

```ts
// packages/kernel/src/contributions.ts:29
publishState(pluginId, batch, onStateActivated: () => void): Disposer | void;
publishApi(pluginId, batch, onApiActivated: () => void): Disposer | void;
publishI18n(pluginId, resources, onI18nActivated: () => void): Disposer | void;
```

**事实**：commit 时传的全是空函数：

```ts
publish(this.publisher.publishState(this.descriptor.id, this.batch, () => {}));
publish(this.publisher.publishApi(this.descriptor.id, this.batch, () => {}));
publish(this.publisher.publishI18n(this.descriptor.id, this.batch.i18n.resources, () => {}));
```

Shell 侧实现根本不接收第三个参数（`plugin-context.ts` 的 `publishState(pluginId, batch)` 只写两个形参）。

**影响**：这三个参数残留自某个更早的设计——大概是"发布后回调通知"的机制，用于两阶段激活（先挂载、待所有就绪后统一激活）。现在无用途，但会让读者以为存在这样的阶段。

**建议处置**：从 `ContributionPublisher` 接口与三个实现中删除。

---

<a id="gap-b4"></a>
### B4. 一批导出无消费者

| 符号 | 位置 | 状态 |
| --- | --- | --- |
| `PluginBoundary` | `ui/src/plugin-boundary.tsx:72` | 从 `index.ts` 导出，无任何使用（`PluginOutlet` 直接用 `PluginErrorBoundary`） |
| `pluginStateKey` | `plugin-sdk/src/state.ts:30` | 仅单测引用，生产无调用 |
| `ensureNamespaceLoaded` | `apps/shell/src/i18n/resource-registry.ts:27` | 仅定义，无调用 |
| `resetShellApiState` | `apps/shell/src/store/api-registry.ts:116` | 仅定义，标注"Shell 主动调用"，实际无人调 |
| `pluginIdFromPath` | `apps/shell/src/app/router.tsx:62` | 仅定义，无调用 |
| `KERNEL_API_SUPPORTED_RANGE` | `contracts/src/discovery.ts:16` | 常量声明，无引用 |
| `isSemverRange` | `contracts/src/discovery.ts:61` | 仅定义。且实现是假的——只有 `length > 0 && <= 128`，注释却写"精确校验由 kernel 内 semver 库执行"，但它自己不做任何精确校验 |
| `SharedModules` | `kernel/src/module-federation.ts:16` | 类型声明，无引用 |
| `AppliedContributions` | `kernel/src/contributions.ts:46` | 仅作为 `commit` 返回类型，无独立消费 |

`isSemverRange` 值得单独提：它看起来是个校验函数，实际只检查长度。若有人用它做 range 校验，会放行 `"not-a-range"` 以外的任意 ≤128 字符串。

**影响**：增加阅读负担与误用风险。这些符号暗示"有这些能力"，实际上要么无用、要么错误。

**建议处置**：删除。`pluginIdFromPath` 与 `resetShellApiState` 是真实需要的功能（深链 URL 解析、登出重置），应在接线后再保留。

---

<a id="gap-b5"></a>
### B5. `navigation.register` 必须在同名 `routes.register` 之后调用，但文档未声明

**声称**：`contracts.md` §3.2 只说“`routeId` 必须引用同插件同批已注册路由”，`plugin-authoring.md` 的示例里把 `routes.register` 写在 `navigation.register` 之前，但没有任何地方说**顺序是强制约束**。

**事实**：`navigationUrlFor` 在 `navigation.register()` **调用时刻**就去查当前已注册的 routes：

```ts
navigation: {
  register: (item) => {
    url: navigationUrlFor(pluginId, item.routeId, resolvedRoutes),  // ← 立即求值
  },
},

function navigationUrlFor(pluginId, routeId, routes) {
  const route = routes.find((r) => r.id === `${pluginId}:${routeId}`);
  return `/plugins/${pluginId}/${route ? route.path : routeId}`;  // ← 找不到就回退 routeId
}
```

用真实 kernel 验证（两个插件只差注册顺序）：

| `activate()` 内顺序 | 路由 path | 最终 nav url |
| --- | --- | --- |
| `routes` → `navigation` | `panel/:id` | `/plugins/probe/panel/:id` ✅ |
| `navigation` → `routes` | `panel/:id` | `/plugins/probe/panel` ❌ |

**影响**：后一种写法**不报错、不告警**，菜单链接静默丢失路径参数。点击后进入 `/plugins/probe/panel`，在路由 `panel/:id` 下不会命中。带参数的页面（详情页、编辑页）几乎必然踩到。

`bufferNavigation` 的校验只检查“routes 数组里有没有这个 id”，而此时 routes 真的已经注册了（只是晚于 navigation），所以**校验通过，错误到不了 buffer 阶段**。

**建议处置**：短期在 `contracts.md` §3.2 与 `plugin-authoring.md` 明确写“`navigation.register` 必须在对应 `routes.register` 之后”；长期把 `navigationUrlFor` 从 `register` 时刻推迟到 `commit` 时刻（届时 routes 已完整），彻底消除顺序依赖。

---

## C 类：语义与文档不符

<a id="gap-c1"></a>
### C1. `DEPENDENCY_REQUIRED` 不存在，实际是 `DEPENDENCY_BLOCKED`（文档侧已修）

**原文档**：`contracts.md` §4 写的是「有活跃依赖方时拒绝停用被依赖插件（`DEPENDENCY_REQUIRED`）」。

**实际**：`PluginErrorCode` 中没有 `DEPENDENCY_REQUIRED`，`kernel.ts:279` 用的是：

```ts
code: 'DEPENDENCY_BLOCKED',
message: `active dependents prevent deactivation: ${dependents.join(', ')}`,
```

`DEPENDENCY_BLOCKED` 确实存在于 `errors.ts:22`。

**影响**：按旧文档写的错误码做分支判断会永远不命中。

**状态**：文档已修正——[contracts.md](contracts.md) §4 现在写的是 `DEPENDENCY_BLOCKED`。代码无需改动。本条保留作为变更记录，勿在旧提交的文档副本上再引用 `DEPENDENCY_REQUIRED`。

---

<a id="gap-c2"></a>
### C2. 失败诊断信息不进入 UI

**声称**：

- `errors.ts` 注释："UI 只显示安全摘要与诊断 ID"
- `PluginError.toSafeSummary()` 返回 `[MKFE-CODE-XXX] plugin "x" failed at phase (CODE)`
- `PluginSnapshotEntry.error` 携带 `code` / `phase` / `message` / `diagnostic` / `retryable`

**事实**：`PluginUnavailablePage` 只渲染 `pluginId`：

```tsx
<h1 data-testid={`plugin-unavailable-${props.pluginId}`}>{t('shell.pluginUnavailable')}</h1>
<p className="font-mono">plugin: {props.pluginId}</p>
```

没有任何组件读 `snapshot().entries[].error`。`toSafeSummary()` 无调用点。

**影响**：

- 用户看到"该插件不可用"，无法区分"没部署"、"加载失败"、"已停用"。
- 运维接到报障后无法从页面拿到诊断 ID，只能翻控制台。
- `retryable` 标记算了但没人用——`onRetry` 属性在 `PluginErrorBoundary` 存在，但 `PluginOutlet` 没传。

见 [lifecycle-and-failure.md](lifecycle-and-failure.md#8-与三层降级的对应)。

---

<a id="gap-c3"></a>
### C3. 激活超时不取消 `activate()`，副作用无法清理

**原文档**：`contracts.md` §4 曾写「操作串行队列；generation/epoch 防迟到结果覆盖」，容易被读成“超时会取消在途操作”。

**实际**：`activateTimeoutMs` 用 `Promise.race` 实现：

```ts
const cleanupResult = await Promise.race([
  Promise.resolve(definition.activate(context)),
  timeout,   // 仅 reject，不取消 activate
]);
```

超时后 `activate()` **继续执行到自然结束**。它后续的 `register()` 调用写入的是已经被丢弃的事务对象，不生效也不报错。而 `record.cleanup` 在超时路径上从未赋值（赋值语句在 `commit` 之后），所以插件在超时后产生的副作用（fetch、timer）**无法清理**。

**影响**：一个 `activate()` 里写了 `setInterval` 的插件，超时后该 timer 永久存活，每次重试再添一个。这是真实的资源泄漏路径。

**建议处置**：在 `createContext` 里把 `signal` 与超时绑定（`AbortSignal.timeout(activateTimeoutMs)` 或 `controller.abort()` on timeout），并在文档中明确"插件必须监听 `context.signal`"。当前 `signal` 只在停用与 `dispose` 时 abort。

---

<a id="gap-c4"></a>
### C4. 插件级 `@ControllerAdvice` 无对应物，但 `PluginErrorBoundary` 只捕获渲染期

这一条属于设计一致性而非缺陷，但容易被误解。

**事实**：错误边界只在 `PluginRoutes` 内部生效，包住 `useRoutes()` 的渲染结果。它**不捕获**：

- `activate()` 抛错（由 kernel catch）
- 事件处理器里的异步异常（React 不捕获）
- `useEffect` 内的异步错误（同上）
- `setTimeout` / `Promise` 内的错误（同上）

**影响**：插件在事件处理器中抛错会导致 `window.onerror`，不进错误边界，页面不显示错误面板。用户看到的是"点击无反应"。

文档（原版 D8）说"运行时 render 抛错 → PluginErrorBoundary 只卸载该插件 outlet 树"，措辞准确，但容易被读成"插件所有运行时错误都被隔离"。

**状态**：文档已补——[plugin-authoring.md](../plugin-authoring.md) §8 现已明确列出“错误边界只捕获渲染期”，并建议插件对事件处理器与异步逻辑自行 try/catch。本条的“建议处置”已落地，保留代码侧现状即可。

---

<a id="gap-c5"></a>
### C5. `registerDiscovery` 二次调用会谎报版本

**事实**：

```ts
// kernel.ts:152
} else {
  // 更新描述符（版本升级路径）
  const record = this.records.get(descriptor.id)!;
  record.descriptor = descriptor;   // 只换描述符，不重新加载
}
```

对一个已 `active` 的插件，清单里把 `version` 从 `1.0.0` 改成 `1.1.0`：

- `record.descriptor.version` → `1.1.0`
- 实际运行的代码仍是 `1.0.0`
- `snapshot()` 报 `version: '1.1.0'`
- `assertIdentity` 不会重跑（它在 `activatePlugin` 内，此处不发生）

**影响**：`compatibility.md` 的“回滚 = 把清单 entry 指回旧 URL”若做热更新，会让 UI 与日志显示错误版本，排查时严重误导。

当前 `registerDiscovery` 只在 `bootstrap.ts` 调用一次，**不可达**。但 [compatibility.md](compatibility.md) 提到“Shell 不缓存 remote（每次激活走 `loadRemote`），回滚 = 改清单 entry”——这个语义暗示了热更新是可能的，一旦实现就会踩到。

**建议处置**：在 reconcile 时，对 active 且 `descriptor.version` 变化的记录，先停用再标记为 `registered` 等待重新激活；或者至少在版本不一致时记 warn。

---

<a id="gap-c6"></a>
### C6. `bootstrap` 兜底用 `innerHTML` 拼接错误

**事实**：

```ts
// apps/shell/src/main.tsx:56
container.innerHTML = `<div role="alert">Shell failed to initialize: ${
  error instanceof Error ? error.message : String(error)
}</div>`;
```

`error.message` 中可能含 entry URL（`URL_REJECTED` 的消息格式是 `entry rejected (reason): <redacted url>`）。`redactUrl` 只截断到 160 字符，不做 HTML 转义。

**影响**：清单里的 entry 若含 `<img onerror=...>`，会被当作 HTML 解析。虽然 entry 必须通过 URL 校验（`new URL()` 可解析、origin 受信），但 `url.toString()` 会保留 query 与 fragment 中的任意字符。同源假设下危害有限，但这是不必要的风险面。

**建议处置**：改用 `textContent` + `document.createElement`，或对消息做 HTML 转义。

---

<a id="gap-c7"></a>
### C7. 失败重试会丢失残留 disposer

**事实**：`retryPlugin` 不重置 `record.disposers`。

```ts
// kernel.ts retryPlugin
async retryPlugin(pluginId: string): Promise<void> {
  if (record.state !== 'failed') throw ...;
  record.state = 'inactive';        // 只改状态
  await this.activatePlugin(pluginId);   // 内部会 record.disposers = applied.disposers
}
```

若停用路径走到一半失败（`rollbackDisposers` 里某个 disposer 抛错），记录停在 `failed` 且 `record.disposers` 里还留着**没执行成功的那几个**。此时重试：新激活成功后 `record.disposers` 被整体覆盖，旧 disposer 从此无引用，永久丢失。

**影响**：这些 disposer 对应的资源（reducer 键、endpoint hooks、i18n bundle）在后续停用时不会被撤销，成为泄漏。影响面窄（需要 disposer 本身抛错才会触发），但一旦触发就是静默的。

**建议处置**：`retryPlugin` 里先把残留 disposer 跑一遍（失败的仅记录日志）再清空数组；或者在 `deactivatePlugin` 的失败路径上把未成功执行的 disposer 写回 `record.disposers` 而不是整体替换。

---

## D 类：共享机制的不对称

<a id="gap-d1"></a>
### D1. `SHARED_DEPENDENCIES` 与 `HOST_WORKSPACE_LIBS` 不同源

**事实**：

- `SHARED_DEPENDENCIES`（`plugin-sdk/src/federation.ts`）含 3 个 workspace 包：`contracts` / `plugin-sdk` / `ui`，`requiredVersion: '*'`。
- `HOST_WORKSPACE_LIBS`（`apps/shell/src/federation/runtime.ts:51`）**硬编码**同样的三个包与版本 `'0.1.0'`，不从 SSOT 派生。

**影响**：新增一个 workspace 包（例如 `packages/analytics`）时，需手动改两处。漏改 `HOST_WORKSPACE_LIBS` 的后果是：Remote 声明 consume 但宿主没提供实例 → Remote 打包自己的副本 → 模块级状态不共享。

对 `plugin-sdk` 而言这个后果是致命的（`endpointHooksRegistry` 分离，插件拿不到 endpoint hooks），且**完全静默**。见 [isolation-and-sharing.md](isolation-and-sharing.md#3-为什么-plugin-sdk-必须是-singleton)。

**建议处置**：让 `HOST_WORKSPACE_LIBS` 从一份清单派生。例如在 `plugin-sdk` 里导出 `WORKSPACE_SHARED_PACKAGES = ['contracts','plugin-sdk','ui'] as const`，宿主侧按此数组用 `import * as` 动态收集——但动态 import 与 MF 的静态注入冲突，实际可能需要构建期生成。至少在构建期加一道校验：`SHARED_DEPENDENCIES` 里每个 `@micro-kernel-fe/*` 必须在 `HOST_WORKSPACE_LIBS` 中存在。

---

<a id="gap-d2"></a>
### D2. `session` 是激活时刻的快照

**事实**：

```ts
// kernel.ts createContext
const session = this.options.session.get();          // ← 激活时取一次
const sessionView = { ...session, hasPermission: (p) => session.permissions.includes(p) };
```

`sessionView` 是闭包捕获的普通对象。此后 `session.get()` 变化不影响已激活插件。

Shell 侧则每次渲染现取：

```tsx
// shell-frame.tsx
const session = props.session.get();
const hasPermission = (permission) => session.permissions.includes(permission);
```

**影响**：用户登录/权限变更后，**导航与路由的权限判断是新的，插件内部 `context.session.hasPermission()` 是旧的**。这个不一致无机制调和。

**建议处置**：文档明确"`context.session` 是激活时刻快照，不要用它做长期权限判断"；或把 `session` 改成 getter（`get session() { return provider.get() }`），代价是每次访问都重建视图对象。

---

## 优先级建议

| 条目 | 影响 | 建议 |
| --- | --- | --- |
| [A1](#gap-a1) lint 空壳 | 架构边界无保护 | 最高——要么补规则，要么删声明 |
| [D1](#gap-d1) workspace 硬编码 | 静默双实例，症状难查 | 高——加构建期校验 |
| [B5](#gap-b5) 导航注册顺序 | 带参页面菜单链接静默损坏 | 高——改文档，长期推迟求值 |
| [A2](#gap-a2) 影子路径 | 结构冗余，误解风险 | 中——删除或接线 |
| [C2](#gap-c2) 诊断不进 UI | 运维不可用 | 中——接 `toSafeSummary` |
| [C3](#gap-c3) 超时不取消 | 资源泄漏 | 中——绑定 signal |
| [B1](#gap-b1) order 无效 | 功能承诺是假的 | 中——5 行可修 |
| [A3](#gap-a3) 串行激活 | 启动时延被低估 | 中——改文档 |
| [C7](#gap-c7) 重试丢 disposer | 静默泄漏 | 中——重试前跑残留 |
| [B2](#gap-b2)/[B3](#gap-b3) 死字段死参数 | 阅读负担 | 低——删除 |
| [B4](#gap-b4) 死导出 | 阅读负担 | 低——删除 |
| [C1](#gap-c1) 错误码错 | 分支不命中 | 低——改文档 |
| [C4](#gap-c4)/[C5](#gap-c5)/[C6](#gap-c6)/[D2](#gap-d2) | 边缘语义 | 低——补文档 |

## 相关

- [architecture.md](architecture.md) 边界纪律的完整声明
- [contribution-pipeline.md](contribution-pipeline.md) 贡献落点
- [lifecycle-and-failure.md](lifecycle-and-failure.md) 失败语义
- [contracts.md](contracts.md) 本文多处引用的“文档声称”原文
- [isolation-and-sharing.md](isolation-and-sharing.md) 共享机制