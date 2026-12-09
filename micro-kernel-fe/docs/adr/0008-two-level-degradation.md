# 两层降级：确定性错误走页面，非确定性错误才走错误边界

Status: accepted

## 背景

前端插件会以多种方式失败，用户看到的应该是不同的东西：

| 失败 | 确定性 | 正确的用户反馈 |
| --- | --- | --- |
| 清单里没有这个插件 | 是（确定性，可静态判定） | "该插件不可用" |
| 插件已停用 | 是 | "该插件不可用" |
| 访问的插件内路径不存在 | 是 | 404 |
| 无权访问这个路由 | 是 | 403 |
| 插件加载失败（网络/chunk 404） | 是（失败已定格） | "该插件不可用" |
| 插件页面渲染时抛错 | **否**（随时可能发生） | 错误边界 + 重试 |
| Shell 自己起不来（清单层错误） | 是 | 全局错误页 |

关键区分不在"错误严重程度"，而在**错误何时可知**。确定性的错误在渲染前就知道，可以直接渲染对应的语义页面；非确定性错误只能靠 React 的错误边界在渲染期捕获。

如果全部用错误边界兜底，会把"插件已停用"这类正常状态渲染成"插件崩溃了"——用户以为出了故障，实际是产品设计。反之，如果全部用语义页面，渲染期抛错就无法捕获，整个组件树会卸载（React 18+ 未捕获错误的行为），连带 Shell 一起白。

## 决策

按"错误可知时机"分两层，**不做单一兜底**：

**第一层：语义页面**（渲染前判定）

`PluginOutlet` 先查 `kernel.view(pluginId)`：

```tsx
const view = kernel.view(pluginId);
if (!view) {
  return <PluginUnavailablePage pluginId={pluginId} />;
}
```

`view()` 只在状态为 `active` 时返回非 `null`。未注册、加载失败、已停用全部走同一个"不可用"页。

插件内路由再分三档：
- 路由匹配且有权 → 渲染组件
- 路由匹配但无权 → `ForbiddenPage`（403）
- 路由未匹配 → `PluginNotFoundPage`

权限检查放在 `element` 内而非路由表过滤，是为了区分 403 与 404——过滤掉的话有权/无权都是"未匹配"。

**第二层：错误边界**（渲染期捕获）

`PluginErrorBoundary` 只包插件页面，`resetToken` 绑定 `location.pathname`：

```tsx
<PluginErrorBoundary pluginId={pluginId} resetToken={location.pathname}>
  <Suspense fallback={<PluginLoadingState pluginId={pluginId} />}>
    {rendered}
  </Suspense>
</PluginErrorBoundary>
```

路径变化时 `componentDidUpdate` 清空 error，实现"换页即恢复"。错误面板带 `role="alert"` 与 `data-plugin` 标识。

**第三层（Shell 级）**：`main.tsx` 的 bootstrap 失败用 `role="alert"` 的 HTML 替换 `#root` 内容。这是唯一会"整页替换"的路径，只在清单层错误时发生。

实现：`apps/shell/src/app/plugin-outlet.tsx`、`packages/ui/src/plugin-boundary.tsx`、`apps/shell/src/main.tsx`、`apps/shell/src/pages/shell-pages.tsx`。

## 否决的备选

**单一全局错误边界**：捕获所有错误但丢失语义。"插件已停用"和"插件崩溃"显示同一页面，用户无法判断该找谁。

**每个插件一个全局边界（在 Shell 根上）**：错误会冒泡到最近的边界。若边界在根上，一个插件崩溃会卸载整个 Shell 内容区。

**用 `try/catch` 包 `activate` 代替错误边界**：`activate` 的同步异常已经由 kernel 捕获并置 `failed`。错误边界解决的是**渲染期**异常，两者互补，不能替代。

**在 `PluginOutlet` 里用 `ErrorBoundary` 包住整个 outlet**（含 Suspense 外层）：这样无法区分"页面渲染错"与"插件加载错"。当前结构把边界放在路由渲染结果外层、Suspense 内层，边界只捕获页面组件。

**用 `react-error-boundary` 库**：需要的能力只有 `getDerivedStateFromError` + `componentDidUpdate` 重置，两处共约 40 行，不值得引入依赖。

## 后果

**收益**

- 用户看到的永远是"符合语义"的页面：不可用 / 403 / 404 / 崩溃，四种状态视觉与文案都不同。
- 插件渲染崩溃不传染 Shell 与其他插件，导航仍然可用。
- 换页自动恢复，不需要用户手动刷新。
- 确定性错误的判定是同步的，发生在渲染前，无额外开销。

**代价**

- **错误边界的 `resetToken` 用 `pathname`，同路径内的崩溃无法通过再次渲染恢复**。例如某页面在特定数据下崩溃，用户刷新同一路径仍是崩溃——需要数据侧修复或离开该路由。
- `PluginErrorBoundary` 在 `componentDidCatch` 里 `console.error` 完整 `componentStack`。这是诊断需要，但意味着生产环境控制台有完整堆栈（不是暴露给用户，但也不是零成本）。
- 三层降级的边界职责靠代码结构维持，没有集中的"错误分类表"。新增失败类型时需要判断该归到哪一层。
- `main.tsx` 的兜底用 `innerHTML` 拼接错误消息，消息中含未经净化的 entry URL。见 [known-gaps.md](../design/known-gaps.md#gap-c6)。

## 重新评估条件

- 需要区分更多失败语义（例如"加载超时"与"插件代码报错"要给用户不同引导）：语义页面需要引入按错误码分派的分支表。
- 需要错误上报（Sentry 等）：应在 `componentDidCatch` 与 kernel 的 logger 处统一埋点，当前只有 console。
- 同路径崩溃恢复成为实际需求：`resetToken` 需要引入额外的重置信号（例如手动重试按钮），当前 `onRetry` 属性已存在但未接线。

## 相关

- 实现：`apps/shell/src/app/plugin-outlet.tsx`、`packages/ui/src/plugin-boundary.tsx`、`apps/shell/src/main.tsx`、`apps/shell/src/pages/shell-pages.tsx`
- 设计：[lifecycle-and-failure.md](../design/lifecycle-and-failure.md)
- 测试：`apps/shell/test/shell-integration.test.tsx`（错误边界隔离）、`tests/e2e/resilience.spec.ts`（7 个故障注入用例）