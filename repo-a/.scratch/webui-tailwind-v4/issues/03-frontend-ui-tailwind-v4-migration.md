# 03: frontend-ui 迁移至 Tailwind CSS v4 与原生 Vite 插件

**What to build:** 将读者门户 `mock-ui/frontend-ui` 升级至 Tailwind CSS v4。移除废弃的 PostCSS 和 Autoprefixer 工具链，接入官方 `@tailwindcss/vite` 原生插件；删除旧版 JavaScript 配置文件；全局样式入口对接共享设计系统主题，保留基础层 body 样式与前台特有的人文长文 `.article-prose` 排版类；完成生产构建与语法解析验证。

**Blocked by:** 01 (共享设计系统主题（SSOT）与架构决策记录（ADR）)

**Status:** ready-for-agent

- [ ] `mock-ui/frontend-ui/package.json` 移除 `postcss` 和 `autoprefixer`，更新 `tailwindcss` 为 v4 并添加 `@tailwindcss/vite`
- [ ] 删除 `mock-ui/frontend-ui/postcss.config.js` 与 `mock-ui/frontend-ui/tailwind.config.js`
- [ ] 更新 `mock-ui/frontend-ui/vite.config.ts`，引入并配置 `@tailwindcss/vite` 插件
- [ ] 重构 `mock-ui/frontend-ui/src/index.css`，采用 `@import "tailwindcss";` 并引入共享主题 `../../theme.css`，保留 `@layer base` 背景文字规则与 `.article-prose` 完整样式规则
- [ ] 执行 `pnpm run build`（`tsc -b && vite build`），构建成功且产物中正确包含超集设计令牌与业务工具类
