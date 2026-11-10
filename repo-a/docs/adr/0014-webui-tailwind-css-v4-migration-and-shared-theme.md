# Web UI 迁移至 Tailwind CSS v4 与共享设计系统主题（SSOT）

Web UI 模块（`mock-ui`）下的后台治理控制台（`admin-ui`）与读者门户（`frontend-ui`）原先采用 Tailwind CSS v3 体系。该体系依赖 PostCSS 与 Autoprefixer 中间件处理流，并且将设计系统的主题变量分散硬编码在各自独立的 `tailwind.config.js` 配置文件中。随着界面迭代，微小色阶与字体差异滋生，缺乏单一事实来源（Single Source of Truth），维护成本高且容易遗漏。同时，Tailwind v3 的 JavaScript 配置方式无法与现代 CSS 原生变量以及 Vite 原生构建链路无缝融合。本 ADR 记录双端升级至 Tailwind CSS v4 及建立共享主题层的核心决策与架构规范。

## 决策

- **构建链路升级：全面切换至 `@tailwindcss/vite` 原生插件，剥离 PostCSS 与 Autoprefixer。**
  在 `admin-ui` 与 `frontend-ui` 的 Vite 配置中直接引入 `@tailwindcss/vite` 插件，将样式编译下沉至底层的高性能编译引擎（Lightning CSS）。彻底从 `package.json` 的 `devDependencies` 中移除 `postcss` 与 `autoprefixer`，消除中间层处理开销，大幅提升冷启动和 HMR 响应速度。

- **配置范式革新：采用 CSS-first 架构，废除 JavaScript 配置文件。**
  彻底删除两端根目录下的 `tailwind.config.js` 与 `postcss.config.js`。完全拥抱 Tailwind CSS v4 的 CSS-first 规范，所有设计系统配置均在 CSS 中声明，不再依赖旧版运行时 JavaScript 解析。

- **设计系统集中化：在 `mock-ui/theme.css` 建立单一事实来源（SSOT）的超集设计主题。**
  在 `mock-ui/` 根目录创建统一的 `theme.css` 文件，使用 Tailwind CSS v4 原生 `@theme` 指令集中声明双端超集设计令牌（Design Tokens）：
  - **森林绿主色系（Forest）**：`--color-forest: #395e47`、`--color-forest-deep: #263b30`、`--color-forest-dark: #1e3025`、`--color-forest-light: #eaf1e7`、`--color-forest-soft: #eff5ed`。
  - **陶土色辅助色系（Terracotta）**：`--color-terracotta: #bd826d`、`--color-terracotta-hover: #a8715d`、`--color-terracotta-soft: #f9eee9`。
  - **中性底色与正文字色（Paper & Ink）**：`--color-paper: #faf9f4`、`--color-ink: #263c2d`。
  - **跨平台字体族（Typography）**：
    - `--font-sans`：融合系统无衬线字体与优质中文字体（`system-ui, -apple-system, "Noto Sans SC", "Microsoft YaHei", sans-serif`）；
    - `--font-serif`：融合人文经典衬线字体（`"Noto Serif SC", "Songti SC", STSong, Georgia, serif`）；
    - `--font-mono`：开发与代码展示等宽字体（`ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace`）。
  这一超集策略既消除了两端在 `dark`、`deep`、`soft` 上的细微微差，又向下兼容现有业务组件已引用的所有颜色类名。

- **应用入口与业务样式解耦：各应用按需挂载共享主题并保留特有排版规则。**
  `admin-ui/src/index.css` 与 `frontend-ui/src/index.css` 分别通过 `@import "tailwindcss";` 导入核心引擎，随后通过 `@import "../../theme.css";` 引入共享设计系统。
  各端特有的基础重置（`@layer base`）及富文本排版类（后台的 `.admin-markdown-preview`，前台的 `.article-prose`）完整保留在各自的 `src/index.css` 中，实现公共设计令牌集中化与端特有业务样式的清晰解耦。

## 后果

- **正向收益**：
  - 双端共享同一套视觉规范，修改品牌色阶或全局字体只需在 `mock-ui/theme.css` 单点维护，彻底杜绝色差偏离。
  - 移除了 PostCSS/Autoprefixer 依赖链条，Vite 编译效率与打包产物体积得到优化。
  - 纯原生 CSS 变量让开发者可在浏览器 DevTools 中直接检查与动态覆写 `--color-*` 变量，开发调试体验显著提升。

- **后续扩展与演化约束**：
  - **禁止在子项目中自立主题**：未来任何新增的公共颜色、间距或字体令牌，必须且只能追加在 `mock-ui/theme.css` 的 `@theme` 块内，严禁在子应用内部创建平行的私有变量定义或退回 JS 配置。
  - **业务特有样式隔离**：若某个组件或页面存在一次性的特殊布局或特定第三方控件样式覆写，必须写在各自项目的 CSS 或组件样式中，严禁侵入公共 `theme.css`。
  - **构建与测试 Seam 约定**：任何涉及前端样式的重构必须以 `pnpm run build`（即 `tsc -b && vite build`）通过为基线，且产物 CSS 中不得残留未解析的 `@tailwind` 或旧版语法。
