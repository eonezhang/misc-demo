# 04: 双端全量构建验证、产物检查与工程文档同步

**What to build:** 对 `mock-ui/admin-ui` 与 `mock-ui/frontend-ui` 执行端到端双端全量编译、静态类型检查与产物分析，确认无任何 Tailwind v3 遗留语法、废弃配置或未解析样式；更新项目根目录 `AGENTS.md`，同步反映 Tailwind CSS v4 架构技术栈。

**Blocked by:** 02 (admin-ui 迁移至 Tailwind CSS v4), 03 (frontend-ui 迁移至 Tailwind CSS v4)

**Status:** ready-for-agent

- [ ] 双端分别执行 `pnpm run build`（`tsc -b && vite build`），无 TypeScript 报错，无 Vite 构建告警
- [ ] 检查双端构建产物 CSS，验证 `@theme` 变量已成功注入，核心样式（`bg-forest`, `bg-terracotta`, `font-sans`, `.admin-markdown-preview`, `.article-prose` 等）均被正确解析并输出有效 CSS 规则
- [ ] 确认工作区无残留的 `tailwind.config.js`、`postcss.config.js` 或旧版未解析的 `@tailwind` 规则
- [ ] 更新 `AGENTS.md` 中的技术栈描述为 Tailwind CSS v4
