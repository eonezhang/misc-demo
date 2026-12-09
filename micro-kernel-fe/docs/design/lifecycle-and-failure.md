# 生命周期与失败语义

- 状态：现行（对应 `0.1.0`）
- 相关：[ADR-0003](../adr/0003-topology-before-code.md)、[ADR-0008](../adr/0008-two-level-degradation.md)、[contribution-pipeline.md](contribution-pipeline.md)

## 1. 状态集合

`PluginState` 共 8 个值（`packages/contracts/src/lifecycle.ts`）：

```text
registered   已进清单，未加载
loading      正在 loadRemote
loaded       模块已拿到，未激活
activating   activate() 执行中，贡献在 buffer
active       贡献已发布，全部可见
deactivating 撤销中
inactive     曾激活，已彻底撤销
failed       任一阶段失败
```

**没有 `error` 或 `crashed` 之类的独立状态**——失败是 `failed` + `error` 字段的组合，不是独立状态。

## 2. 状态转移

```mermaid
stateDiagram-v2
    [*] --> registered: registerDiscovery
    registered --> loading: activatePlugin
    loading --> loaded: loader.load 成功
    loaded --> activating: 身份校验通过
    activating --> active: commit 成功
    active --> deactivating: deactivatePlugin
    deactivating --> inactive: disposer + cleanup 完成
    deactivating --> failed: disposer 失败

    registered --> failed: 依赖未激活
    loading --> failed: 网络/超时/模块非法
    loaded --> failed: 身份不匹配
    activating --> failed: 激活异常/超时/校验失败

    failed --> inactive: deactivatePlugin
    inactive --> loading: retryPlugin
    failed --> loading: retryPlugin
```

两处不走寻常路：

- **`failed → inactive` 允许**。`deactivatePlugin` 的守卫是 `state !== 'active' && state !== 'failed'` 才拒绝，所以 `failed` 可以停用（用于清理残留 disposer）。这是 `retryPlugin` 之外的清理路径。
- **`retryPlugin` 先改状态再激活**：`failed → inactive`（同步）然后 `activatePlugin`（过队列），所以状态图上严格是 `failed → inactive → loading`。

## 3. 每个状态允许的操作

| 当前状态 | `activatePlugin` | `deactivatePlugin` | `retryPlugin` |
| --- | --- | --- | --- |
| registered | 执行 | 拒绝 `CONTRIBUTION_CONFLICT` | 拒绝（要求 failed） |
| loading | 拒绝 `CONTRIBUTION_CONFLICT` | 拒绝 | 拒绝 |
| loaded | 拒绝 | 拒绝 | 拒绝 |
| activating | 拒绝 | 拒绝 | 拒绝 |
| active | **no-op 返回** | 执行 | 拒绝 |
| deactivating | 拒绝 | 拒绝 | 拒绝 |
| inactive | 执行 | **no-op 返回** | 拒绝 |
| failed | 执行（会走一遍加载） | 执行 | 执行 |

注意 `activatePlugin` 对 `active` 是静默 no-op 而非报错；`deactivatePlugin` 对 `inactive` 也是 no-op。这两个是幂等设计，便于 reconcile 与重试路径无条件调用。

## 4. 失败矩阵

`activatePlugin` 的 catch 块做了两件事：把错误规范化为 `PluginError`，然后按"是否值得重试"打标。

```ts
const pluginError = toPluginError(error, pluginId, record.state as never, 'ACTIVATION_FAILED');
if (record.state === 'loading' || pluginError.code === 'LOAD_TIMEOUT' || pluginError.code === 'NETWORK') {
  pluginError.retryable = true;
}
record.error = pluginError;
record.state = 'failed';
```

| 失败点 | 错误码 | 记录的 `state` 时机 | `retryable` | 重试有意义？ |
| --- | --- | --- | --- | --- |
| 依赖未激活 | `DEPENDENCY_MISSING` | `registered` | false | 是（先激活依赖），但系统不认为可重试 |
| 清单校验失败 | `SCHEMA_INVALID` / `URL_REJECTED` / `VERSION_INCOMPATIBLE` | 不进入（`registerDiscovery` 抛错） | — | 整份清单拒绝 |
| `loadRemote` 网络失败 | `NETWORK` | `loading` | **true** | 是 |
| 加载超时（10s） | `NETWORK`（message 含 `timeout`） | `loading` | **true** | 是 |
| 模块不是 `PluginDefinition` | `MODULE_INVALID` | `loading` | **true** | **否**（产物本身错了） |
| 插件 ID/版本与清单不符 | `IDENTITY_MISMATCH` | `loaded` | false | 否（需重新部署或改清单） |
| `activate()` 抛错 | `ACTIVATION_FAILED` | `activating` | false | 视具体错误；系统不支持 |
| 激活超时（15s） | `LOAD_TIMEOUT` | `activating` | **true** | 是 |
| 路由 ID 冲突 | `CONTRIBUTION_CONFLICT` | `activating` | false | 否（需改 routeId） |
| 贡献校验失败 | `CONTRIBUTION_INVALID` | `activating` | false | 否（需改代码） |
| 发布时 disposer 失败 | `ACTIVATION_FAILED` 或 `DEACTIVATION_FAILED` | `activating` | false | 视情况 |

三个值得注意的偏差：

1. **`MODULE_INVALID` 被标为可重试**，因为判断条件里有 `record.state === 'loading'`。但模块结构错误重试不会好。这个标签会误导 UI 显示"重试"按钮。
2. **激活超时用 `LOAD_TIMEOUT` 编码**，没有独立的 `ACTIVATION_TIMEOUT`。日志里两者无法区分。
3. **`DEPENDENCY_MISSING` 不可重试**，尽管"先激活依赖再重试"是完全合理的路径。它发生在 try 块内但在 `record.state = 'loading'` 之前，因此没被 `loading` 分支捕获。

## 5. 两个超时的实际行为

| 超时 | 默认值 | 可配置 | 实现方式 | 超时后 |
| --- | --- | --- | --- | --- |
| 加载 | `loadTimeoutMs ?? 10_000` | 是（kernel 选项，bootstrap 未传） | `AbortController` + `setTimeout(abort)` | 底层请求**仍在继续**，只是 Promise 不再等待 |
| 激活 | `activateTimeoutMs ?? 15_000` | 是（同上） | `Promise.race([activate(), timeout])` | `activate()` 继续执行到自然结束，其结果被丢弃 |

两处都不是真正的取消：

- 加载超时：`runtime.ts` 里的 `loadRemote` 用 `Promise.race` 包装，注释明确写了"当前超时后底层请求仍继续"。
- 激活超时：`Promise.race` 不取消 `activate()`。若插件在超时后继续 `register()`，这些调用写入的是一个**已经被丢弃的事务对象**（`runActivation` 已返回），不会生效，也不会报错。

**因此 `activate()` 里长时间运行的逻辑不会因为超时而停止，只是其结果被无视。** 副作用（发起 fetch、设置定时器）仍会发生，此时 `record.cleanup` 为 `null`（超时路径没走到赋值），这些副作用无法被清理。

## 6. generation：丢弃迟到结果

每个 `PluginRecord` 有 `generation` 计数器，**每次状态转换前递增**：

```ts
const generation = ++record.generation;
// ... 异步操作 ...
const definition = await this.loadWithDedup(record, generation);
if (this.disposed || record.generation !== generation) {
  return;   // 迟到结果丢弃
}
```

三处检查：

| 位置 | 若 generation 变了 |
| --- | --- |
| 加载返回后 | 直接 return，不设 `definition`，不改状态 |
| 激活返回后 | **先回滚刚发布的贡献**（`rollbackDisposers(applied.disposers)`）再 return |
| 停用末尾 | 直接 return，不改 `disposers` / `cleanup` / 状态 |

**第二处是关键**：并发操作在激活期间介入时，已发布的贡献必须回滚，否则会留下孤儿 reducer/endpoint。这是 `generation` 机制里唯一有副作用的检查。

`dispose()` 对所有记录 `generation++` 并 `abort()`，等于让所有在途操作作废。

## 7. reconcile：清单二次注册

`registerDiscovery` 支持重复调用，行为分三步：

```text
1. 停用已移除或被禁用的 active 插件（按依赖逆序）
2. 注册新清单中的插件（已存在的只更新 descriptor）
3. 删除既不在新清单、也不在禁用列表、且非 active 的记录
```

**第一步的拓扑失败降级**（源码注释明确）：

```ts
try {
  topoOrder = resolveActivationOrder(allDescriptors.filter(...)).reverse();
} catch {
  topoOrder = [...toDeactivate];   // 退化为无序停用
}
```

理由：active 子集的依赖可能不完整（某 active 插件依赖一个已停用的插件），`resolveActivationOrder` 会抛 `DEPENDENCY_MISSING`。但 reconcile 是"尽力而为的清理"，不应因此阻断整份清单注册。

**停用是异步的**：`void this.deactivatePlugin(id).catch(...)`，不阻塞 `registerDiscovery` 同步返回。因此 `registerDiscovery` 返回后，被移除的插件可能仍短暂处于 `active`。

## 8. 与三层降级的对应

生命周期状态决定了用户看到什么（详见 [ADR-0008](../adr/0008-two-level-degradation.md)）：

| kernel 状态 | `view()` 返回 | 用户看到 |
| --- | --- | --- |
| `active` | 视图对象 | 插件页面 |
| `registered` / `loading` / `loaded` / `activating` | `null` | "该插件不可用" |
| `deactivating` / `inactive` | `null` | "该插件不可用" |
| `failed` | `null` | "该插件不可用" |
| 不在 records 中 | `null` | "该插件不可用" |

**`failed` 与 `inactive` 在用户侧完全无法区分**。两者都是"该插件不可用"，页面不显示错误码、诊断 ID，也不提供重试按钮。`PluginSnapshotEntry` 里带了 `error.code` / `diagnostic` / `retryable`，但 `PluginUnavailablePage` 没有消费它们。

这是当前实现的一个明显缺口：`PluginError.toSafeSummary()` 与 `diagnostic` 的设计目的正是"给用户看安全摘要 + 诊断 ID"，但这条链路在 UI 侧断掉了。见 [known-gaps.md](known-gaps.md#gap-c2)。

## 9. 状态机的已知薄弱点

| 薄弱点 | 后果 | 位置 |
| --- | --- | --- |
| `retryPlugin` 不过 `opQueue` | 与并发中的 `deactivatePlugin` 存在窗口，靠 `generation` 兜底 | `kernel.ts` `retryPlugin` |
| 重试不清理残留 disposer | 停用路径停在 `failed` 时，旧 disposer 被新激活覆盖而丢失 | `contribution-pipeline.md` §6 |
| 激活超时不取消 `activate()` | 副作用无法清理（`record.cleanup` 为 null） | 本文 §5 |
| `deactivatePlugin` 拒绝非 active/failed | 停在 `loading` 状态的插件无法停用，只能等它自己完成 | `kernel.ts` 守卫 |
| `PluginPhase` 缺 `failed` | `toPluginError(..., record.state as never)` 用断言绕过类型 | `errors.ts` / `kernel.ts:233` |

最后一条看似只是类型问题，但它意味着**失败错误里记录的 `phase` 永远不可能是 `failed`**——因为 `failed` 是失败的结果而非失败发生的位置，这个设计其实是对的，只是类型上没有表达出来。

## 相关

- [contribution-pipeline.md](contribution-pipeline.md) 激活在 `activating` 内部做什么
- [known-gaps.md](known-gaps.md) 失败诊断链路断裂、重试丢失 disposer
- [ADR-0003](../adr/0003-topology-before-code.md) 为什么静态错误在离开 `registered` 之前就抛出
- [ADR-0008](../adr/0008-two-level-degradation.md) 状态如何映射到用户可见页面