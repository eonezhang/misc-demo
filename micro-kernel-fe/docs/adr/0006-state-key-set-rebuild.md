# 停用靠键集变化重建 state 树，不靠引用比较

Status: accepted

## 背景

Shell 有一个动态组合的 reducer：

```text
{
  shell: ...,
  plugins: {
    greeting: { greetings: ... },
    dependent: { ... }
  },
  shellApi: ...
}
```

插件激活时往 `plugins.<pluginId>` 挂 reducer，停用时删除。Redux 的 `replaceReducer` 只负责换掉根 reducer，**不负责清理已有 state**。如果新 reducer 不承认旧的 key，那个 key 就变成孤儿——留在 state 里但无人读取，直到下一次激活时被当作"已有值"复用。

典型症状：插件停用再激活，页面显示的计数、历史记录不是初值，而是上次的残留。

标准做法有两种：

1. **引用相等短路**：新 state === 旧 state 就返回旧引用（Redux 生态的常规优化，避免无谓重渲染）。
2. **键集比较**：比较注册表的 key 集合与 state 的 key 集合，任何一侧多出或少掉 key 都视为变化。

两者冲突。短路优化会让"删掉一个 key"这种变化不被感知——reducer 集合变了，但对剩余 key 的计算结果可能恰好一致，于是函数返回旧 state，孤儿 key 留在里面。

## 决策

`combineReducersForPlugins` **显式比较键集**，不做引用相等短路：

```ts
// 注册表键集变化（插件全部 slice 注销后删除插件 state）也视为变化
if (state !== undefined && Object.keys(next).length !== Object.keys(state).length) {
  changed = true;
}
return changed ? next : state;
```

外层 `combineRoot` 同理，比较 `Object.keys(next).length !== Object.keys(state ?? {}).length`。

删除路径也做了对称处理：`pluginReducers(pluginId, sliceName, null)` 会 `delete slices[sliceName]`，该插件没有剩余 slice 时连 `map[pluginId]` 一起删。

实现：`apps/shell/src/app/store.ts`。

## 否决的备选

**只做引用相等短路**（`if (previous === value) return state`）：孤儿 state 不会被清除，停用→激活会读到旧数据。这是本决策要解决的核心问题。

**停用时手动 `delete state.plugins[pluginId]`**：需要直接改 state 对象，违反 Redux 不可变约定；且删除时机、顺序、并发都要手工维护。键集重建把这件事变成 reducer 的自然结果。

**每次 `replaceReducer` 都重置整个 `plugins` 子树的 state**：会连带清掉其他活跃插件的状态，不可接受。

**用 `redux-injector` 之类的第三方动态注入库**：引入外部依赖解决一个约 40 行的问题，且第三方库未必处理键集变化。

## 后果

**收益**

- 停用即彻底回收：reducer 与 state 同时消失，重新激活从初值开始。
- 无需手工维护删除逻辑，删除是组合假设的自然推论。
- 同一机制同时服务于"插件停用"和"插件全部 slice 注销"两种情形。

**代价**

- **每次 action 都要遍历键集并比较长度**。相比引用短路，这是持续的、每个 dispatch 都付出的成本。当前插件数量与 slice 数量下可忽略，但这是真实开销。
- 键集长度相等但内容不同（例如此时删 `a` 同时加 `b`）时，长度比较感知不到——依赖内层 `pluginChanged` 标记兜底。这是实现上的一个薄弱点。
- `combineRoot` 与 `combineReducersForPlugins` 是两套手写组合器，语义相近但独立维护，改动容易只改一处。
- `ReducerRegistry` 是实例级的（挂在 store 上），不是模块级单例。这是为了支持测试中多 store 并存，代价是访问需要 `getRegistry(store)` 这一层间接。

## 重新评估条件

- 插件/slice 数量增长到 dispatch 开销可测量：应改为维护显式的键集快照，用集合比较替代 `Object.keys` 每次分配。
- 需要保留插件 state 跨停用（例如草稿恢复）：键集重建语义要改，且必须定义"什么算插件的持久状态"，这属于新能力。
- 引入 Redux 之外的状理方案：本决策只对 Redux 成立。

## 相关

- 实现：`apps/shell/src/app/store.ts`、`apps/shell/src/store/reducer-registry.ts`
- 设计：[contribution-pipeline.md](../design/contribution-pipeline.md#4-各贡献面的真实落点)、[isolation-and-sharing.md](../design/isolation-and-sharing.md)
- 测试：`apps/shell/test/shell-integration.test.tsx`（"停用后导航与路由撤销、reducer 状态删除"）