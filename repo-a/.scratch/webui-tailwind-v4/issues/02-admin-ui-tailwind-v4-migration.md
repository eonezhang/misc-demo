# 02: admin-ui 迁移至 Tailwind CSS v4 与原生 Vite 插件

**What to build:** 将后台治理控制台 `mock-ui/admin-ui` 升级至 Tailwind CSS v4。移除废弃的 PostCSS 和 Autoprefixer 工具链，接入官方 `@tailwindcss/vite` 原生插件；删除旧版 JavaScript 配置文件；全局样式入口对接共享设计系统主题，保留基础层 body 样式与后台特有的 `.admin-markdown-preview` 排版类；完成生产构建与语法解析验证。

**Blocked by:** 01 (共享设计系统主题（SSOT）与架构决策记录（ADR）)

**Status:** ready-for-agent

- [x] `mock-ui/admin-ui/package.json` 移除 `postcss` 和 `autoprefixer`，更新 `tailwindcss` 为 v4 并添加 `@tailwindcss/vite`
- [x] 删除 `mock-ui/admin-ui/postcss.config.js` 与 `mock-ui/admin-ui/tailwind.config.js`
- [x] 更新 `mock-ui/admin-ui/vite.config.ts`，引入并配置 `@tailwindcss/vite` 插件
- [x] 重构 `mock-ui/admin-ui/src/index.css`，采用 `@import "tailwindcss";` 并引入共享主题 `../../theme.css`，保留 `@layer base` 背景文字规则与 `.admin-markdown-preview` 完整样式规则
- [x] 执行 `pnpm run build`（`tsc -b && vite build`），构建成功且产物中正确包含超集设计令牌与业务工具类

## Comments

- 依赖更新：在 `mock-ui/admin-ui/package.json` 中移除了 `postcss` 与 `autoprefixer`，将 `tailwindcss` 升级至 `^4.0.0`，并引入 `@tailwindcss/vite` 原生插件；通过 `pnpm install` 完成依赖锁定与安装。
- 配置简化：删除了废弃的 `mock-ui/admin-ui/postcss.config.js` 与 `mock-ui/admin-ui/tailwind.config.js`。
- 构建流接入：在 `mock-ui/admin-ui/vite.config.ts` 中导入并注册 `@tailwindcss/vite` 插件。
- 样式重构：更新 `mock-ui/admin-ui/src/index.css`，以 CSS-first 方式接入 `@import "tailwindcss";` 并挂载共享主题 `@import "../../theme.css";`，完整保留了 `@layer base` 背景与字色规则以及 `.admin-markdown-preview` 业务排版样式。
- 产物验证：执行 `pnpm run build` 构建成功，检查编译生成的 `dist/assets/*.css`，确认共享主题令牌（森林绿系列、陶土系列、墨水色系列与字体族）以及排版类完整正确输出，无遗留 `@tailwind` 指令。

