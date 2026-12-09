# 贡献先入 buffer，校验通过后原子发布

Status: accepted

## 背景

插件在 `activate()` 中注册贡献。有两种时机选择：

1. **立即生效**：`context.routes.register(...)` 一调用就往宿主路由表里加一条。
2. **先暂存后发布**：注册只写进私有 buffer，`activate()` 返回后统一校验并一次性挂载。

区别在于**失败时用户能看到什么**。若立即生效，插件注册了 3 条路由后在同一句 `activate()` 里抛错，前 3 条已经在路由表里了——撤销它们需要精确记录"谁加了什么、按什么顺序加"，而撤销本身也可能失败。

更麻烦的是 UI 的中间态。立即生效意味着 reducer 已挂、菜单项已加、路由已匹配，但页面组件可能还没准备好对应数据。用户会看到半渲染的菜单、点击报错的新入口。

## 决策

`activate()` 期间所有 `register()` 只写进**事务私有 buffer**，不产生任何副作用。`activate()` 返回后按固定顺序发布：

```text
activate(context) 返回
  → bufferRoutes    校验路由 ID 唯一性、path 合法性、permission 格式
  → bufferNavigation 校验 routeId 引用存在、labelKey 格式
  → bufferState     校验 sliceName 格式、批内重复、与已有批次冲突
  → bufferI18n      校验资源结构
  → commit          按 routes → state → api → navigation → i18n 发布
                    任一步抛错 → 逆序执行已收集的 disposer → 抛聚合错误
```

顺序是刻意的，不是任意的：`state` 先于 `navigation`，因为菜单标签要读 i18n，而 i18n 在最后。`routes` 最先，因为 `navigation` 的 URL 由同批 route 的 `path` 派生。

停用是对称撤销：每个 `publish*` 返回一个 `disposer`，`commit` 按发布顺序 `push` 进数组，撤销时逆序遍历。`rollbackDisposers` 会继续执行剩余 disposer 即使某个失败，并把多个失败聚合成 `AggregateError`。

实现：`packages/kernel/src/contributions.ts`。

## 否决的备选

**立即生效 + 失败时回滚**：需要一个全局的"撤销栈"，且撤销动作本身可能失败（例如 `removeResourceBundle` 对不存在的 namespace、`replaceReducer` 期间正在渲染）。事务会把"失败"变成一个原子事件，回滚是在**已知的、封闭的** disposer 列表上做的，不在一个共享可变结构上做。

**只做校验不做暂存**（先全部校验，再让插件重新注册一遍）：要求插件把注册逻辑写两遍，或要求 `activate` 幂等可重放，两者都增加插件作者负担。

**部分发布**（路由先上，state 后上，各自独立失败）：UI 会看到路由可达但 store 没有对应 slice 的窗口，此时组件 `useSelector` 得到 `undefined` 而不是初值。

## 后果

**收益**

- 失败永远发生在**可见性之前**。插件失败时贡献零可见，不存在"挂了一半"的中间态。
- 撤销有确定的顺序和确定的边界，不依赖插件配合。
- 五类贡献共享同一套校验与回滚逻辑，新增贡献类型只需实现 `publishX` 与 `bufferX`。

**代价**

- `activate` 期间注册的贡献在返回前完全不可见。若插件在 `activate` 内部就想读自己刚注册的路由（例如根据路由生成菜单），拿不到——必须自己持有中间变量。示例插件 `greeting` 就是这么做的。
- 事务对象持有全部贡献直到 `commit`，插件注册大量贡献时有一次性内存峰值（可忽略，但不是零）。
- **`publishRoutes` 与 `publishNavigation` 的 disposer 在真实 Shell 中不承担可见性职责**。Shell 的路由表是静态的 `plugins/:pluginId/*`，插件内路由由 `PluginOutlet` 从 `kernel.view()` 动态读取；菜单由 `kernel.activeViews()` 驱动。这两类贡献的"发布"实际只写进一个没有生产消费者的 `PublishedRoutesState`。详见 [known-gaps.md](../design/known-gaps.md#gap-a2)。

## 重新评估条件

- 出现需要在 `activate` 内部读取已注册贡献的需求（例如插件之间协作）：说明事务边界需要暴露只读的"草稿视图"，应新增 ADR。
- 新增的贡献类型无法表达为"可逆"（例如会写外部系统的操作）：事务模型只覆盖进程内可逆资源，不可逆副作用需要独立的补偿协议。
- 贡献数量增长到 `commit` 阶段耗时可见：当前 `commit` 同步顺序执行，可考虑分阶段提交与进度反馈。

## 相关

- 实现：`packages/kernel/src/contributions.ts`（`ContributionTransaction`、`rollbackDisposers`）
- 设计：[contribution-pipeline.md](../design/contribution-pipeline.md)、[lifecycle-and-failure.md](../design/lifecycle-and-failure.md)
- 契约细节：[contracts.md](../design/contracts.md)