# 五层命名空间隔离，取代运行时 CSS 沙箱

Status: accepted

## 背景

多个团队向同一宿主注入 UI，冲突面有五处：

| 冲突面 | 冲突形态 |
| --- | --- |
| 路由 | 两个插件都注册 `/home` |
| Redux | 两个插件都用 slice 名 `main` |
| RTK Query | 两个插件都注入 endpoint `list` |
| i18n | 两个插件都用 key `title` |
| CSS | 插件的 `.card` 影响其他插件与 Shell |

主流微前端方案（qiankun、single-spa、wujie）主要用**运行时隔离**解决 CSS 与全局变量：shadow DOM、`<iframe>`、或 `with` 沙箱代理 `window`。这些方案适合"子应用整页接管路由"的模型。

本项目的插件粒度不同：插件贡献的是**组件树内的路由节点**，不是整页应用。插件页面与 Shell 导航栏共存于同一个 React 树，共享同一个 store 与 i18n 实例——这是刻意设计的（见 [ADR-0001](0001-minimal-frozen-contract.md) 的能力模型），但代价是 shadow DOM / iframe 这类隔离手段不适用：它们会切断 React 树与 Context。

## 决策

不做运行时沙箱，改用**五层静态命名空间 + 构建期扫描边界**：

| 层 | 规则 | 强制点 | 撤销方式 |
| --- | --- | --- | --- |
| 路由 | `/plugins/<pluginId>/**`，path 必须相对且不含 `..`/`//`/反斜杠 | `isValidRelativePath` | 撤销发布 |
| Redux | `plugins.<pluginId>.<sliceName>` | `ReducerRegistry` 挂载位置 | 键集重建（[ADR-0006](0006-state-key-set-rebuild.md)） |
| RTK Query | endpoint `mk<PascalPluginId>_<name>`，tag `plugin:<pluginId>:<tag>`，URL `/api/plugins/<pluginId>/**` | `globalEndpointName` / `globalTag` / `pluginApiBasePath` | hooks 注销 + 缓存清理 |
| i18n | namespace `plugin:<pluginId>` | `pluginNamespace` | `removeResourceBundle` |
| CSS | Tailwind `source(none)` + 精确 `@source`；插件根 `[data-plugin='<pluginId>']` | 构建期扫描范围 | DOM 卸载即消失 |

**CSS 单独说明**：Remote 构建只引入 `tailwindcss/theme.css` 与 `tailwindcss/utilities.css`，**不引入 preflight**——全局 reset 由 Shell 独占，避免重复定义导致后加载的插件重置前面插件的样式。插件自定义样式必须以 `[data-plugin='<pluginId>']` 限定，禁止裸元素选择器。

导航 URL 由内核从同批注册路由的 `path` 派生（`/plugins/<id>/<path>`），不按 routeId 拼接——保证菜单链接与真实路由永远一致。

实现：`packages/contracts/src/contributions.ts`（校验）、`packages/plugin-sdk/src/api.ts`（命名派生）、`apps/shell/src/app/store.ts`（挂载点）、`plugins/greeting/src/styles.css`（CSS 边界示例）。

## 否决的备选

**shadow DOM 隔离**：切断 React Context 与 store，插件组件无法使用宿主的 Redux/i18n。且 shadow root 内的样式注入、焦点管理、无障碍语义都会出问题。

**iframe / wujie**：插件整页接管，与"组件树内贡献"的模型冲突。通信成本、路由同步、状态共享全部需要额外协议。

**qiankun / single-spa**：同上。这两个框架的设计前提是子应用拥有自己的路由与渲染根。

**构建期 CSS Module 强制加前缀**（PostCSS 自动改写所有选择器）：能防冲突，但会让 Tailwind 的 utility 类名也被改写，破坏其设计。`[data-plugin]` 作用域约定用一次属性选择器换取全部自由度。

**运行时 CSS 隔离（insertRule 拦截 + 规则改写）**：需要 hook `CSSStyleSheet` 与 `style` 标签插入，兼容性与性能风险高，且无法覆盖已在构建产物中的样式。

## 后果

**收益**

- 没有沙箱运行时开销，没有跨树通信成本。
- 插件能正常使用宿主的 store / i18n / 路由，这是"组件树内贡献"模型的核心价值。
- 冲突在**构建期或激活期**暴露（路径校验、`CONTRIBUTION_CONFLICT`），而非用户可见的样式错乱。

**代价**

- **CSS 隔离靠约定，不是强制**。插件写 `h1 { color: red }` 不会被任何机制阻止，会污染全局。`[data-plugin]` 只是文档要求，没有 lint 规则检查（见 [known-gaps.md](../design/known-gaps.md#gap-a1)）。
- 无 JS 沙箱：插件能访问 `window`、`document`、宿主的 DOM。信任边界在"清单校验 + origin 白名单"，不在运行时隔离。插件是可信构建产物。
- `trustedOrigins` 之外的 origin 无法加载，但同名 origin 上的任意插件代码都完全可信。
- CSS 层叠顺序仍然依赖加载顺序。同类选择器（都是 `[data-plugin] .card`）在不同插件间不会冲突，但与 Shell 自身的样式可能互相影响。
- Tailwind 的 `source(none)` 要求每个插件显式列出自己的源文件。新增页面文件忘记加 `@source`，该文件的类名不会生成——症状是"样式突然没了"，原因不直观。

## 重新评估条件

- 需要接入不完全可信的第三方插件：五层命名空间完全不够，必须引入真正的沙箱（iframe 或 Worker），这会放弃"共享 store"的模型，属于根本性变更。
- CSS 冲突成为实际事故：应补 lint 规则强制 `[data-plugin]` 前缀，而不是升级到运行时隔离。
- 出现需要跨插件共享 slice 或 endpoint 的需求：当前命名空间是硬隔离，共享需要显式打破，需新增 ADR。

## 相关

- 实现：`packages/contracts/src/contributions.ts`、`packages/plugin-sdk/src/api.ts`、`apps/shell/src/app/store.ts`、`packages/ui/src/app-frame.tsx`
- 设计：[isolation-and-sharing.md](../design/isolation-and-sharing.md)、[contribution-pipeline.md](../design/contribution-pipeline.md)
- 契约细节：[contracts.md](../design/contracts.md)