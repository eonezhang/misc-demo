# Web UI 迁移至 Tailwind CSS v4、共享令牌与共享 UI 模块（SSOT）

Web UI 工作区包含后台控制台 `apps/admin-ui` 与读者门户 `apps/frontend-ui`。原先两端各自复制 `tokens.css`、`theme.css`、错误边界、加载态与基础控件，逐渐产生色值、控件密度和运行行为漂移；工作区虽已建立 `packages/ui` 与 `packages/components`，但其实现未被实际消费。本文记录双端共享 Tailwind v4 令牌、共享 UI 模块与端级样式边界的当前约定。

## 决策

- **构建链路继续使用 Tailwind CSS v4 原生 Vite 插件。**
  `@tailwindcss/vite` 直接编译 CSS；工作区不恢复 PostCSS、Autoprefixer、`tailwind.config.js` 或 JavaScript 运行时主题配置。

- **双端共享令牌拆成两份明确职责的唯一真源。**
  - `web-ui/apps/theme-tokens.css`：`@theme` 中登记 primitive 色阶、semantic 浅色值、间距、字体、断点、层级、阴影与组件规格；它以当前运行中的纸砂 / 珊瑚红 / 多语义辅助色体系为基线。
  - `web-ui/apps/theme.css`：`@custom-variant dark`、`color-scheme`、深色冷存储与系统偏好兜底。
  - 两端唯一实际样式入口都按 `tailwindcss → theme-tokens.css → theme.css` 顺序导入；不得再创建应用内的 `tokens.css` 或 `theme.css` 平行副本。

- **共享几何值为超集，端级密度仅做有限覆写。**
  门户的读者流式排版、38/44/48px 按钮、36/46/48px 输入与 601/821/1021 断点是共享超集；后台在自身 `src/styles/index.css` 中仅覆写已经确认有控制台密度需求的组件变量与 640/760/980 断点，不得复制整份色板或暗色主题。

- **基础 UI 模块必须通过工作区包消费。**
  - `web-ui/packages/components` 是 `Button`、`Input`、`Card`、`StatusPill`、`Badge`、`Checkbox`、`Select`、`Switch`、`Textarea` 与 `cn` 的唯一实现。
  - `web-ui/packages/ui` 是跨应用 `ErrorBoundary` 与 `LoadingState` 的唯一实现；`appearance='reader' | 'console'` 显式表达两端错误与加载呈现。
  - 两个应用只保留 `src/components/index.ts` 与 `src/shared/ui/index.ts` 作为 FSD 出口，所有业务页不得再创建相同名称的平行基元。

- **应用私有样式只承载端级排版与业务结构。**
  后台的 `.admin-markdown-preview`、门户的 `.article-prose`、各端全局重置、布局外壳与一次性业务布局继续留在实际运行的 `apps/*/src/styles/index.css` 中；废弃的 `apps/*/src/app/styles/index.css` 不再作为第二入口。

- **Tailwind 必须扫描共享包源码。**
  双端入口用 `@source` 显式包含 `packages/components/src` 与 `packages/ui/src`，避免共享源码位于应用根目录之外时漏出类名或在生产产物中缺少交互状态样式。

## 后果

- 双端基础色彩、暗色映射与共享控件行为只在工作区共享文件中维护；一个改动可同步覆盖后台与前台。
- 后台控制台密度和门户阅读密度通过语义化组件变量区分，而不是复制整套组件源码或重新定义一组品牌色。
- 门户 `Article` 的真实 `bodyHtml` 由实际挂载的 `.article-prose` 排版；删除应用级死样式入口不会再静默失去长文样式。
- 新增公共色值、间距、字体或基础 UI 行为时，必须先判断是否属于工作区共享语义；若属于共享语义，只能修改 `apps/theme-tokens.css`、`apps/theme.css`、`packages/components` 或 `packages/ui`，不得在子应用重建第二份真源。
- 前端样式或共享包重构的最低验证是 `pnpm install`、`pnpm typecheck`、`pnpm lint` 与 `pnpm build`；共享包自己的 `typecheck/build` 必须先于应用构建通过。
