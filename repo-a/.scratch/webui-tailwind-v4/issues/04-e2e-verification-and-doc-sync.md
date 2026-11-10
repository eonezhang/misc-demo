# 04: 双端全量构建验证、产物检查与工程文档同步

**What to build:** 对 `mock-ui/admin-ui` 与 `mock-ui/frontend-ui` 执行端到端双端全量编译、静态类型检查与产物分析，确认无任何 Tailwind v3 遗留语法、废弃配置或未解析样式；更新项目根目录 `AGENTS.md`，同步反映 Tailwind CSS v4 架构技术栈。

**Blocked by:** 02 (admin-ui 迁移至 Tailwind CSS v4), 03 (frontend-ui 迁移至 Tailwind CSS v4)

**Status:** ready-for-agent

- [x] 双端分别执行 `pnpm run build`（`tsc -b && vite build`），无 TypeScript 报错，无 Vite 构建告警
- [x] 检查双端构建产物 CSS，验证 `@theme` 变量已成功注入，核心样式（`bg-forest`, `bg-terracotta`, `font-sans`, `.admin-markdown-preview`, `.article-prose` 等）均被正确解析并输出有效 CSS 规则
- [x] 确认工作区无残留的 `tailwind.config.js`、`postcss.config.js` 或旧版未解析的 `@tailwind` 规则
- [x] 更新 `AGENTS.md` 中的技术栈描述为 Tailwind CSS v4

## Comments

- **双端全量编译验证**：
  - `mock-ui/admin-ui`：执行 `pnpm run build`（`tsc -b && vite build`）顺利通过，1612 个模块成功转换，生产产物生成完毕，无任何 TypeScript 报错或 Vite 告警。
  - `mock-ui/frontend-ui`：执行 `pnpm run build`（`tsc -b && vite build`）顺利通过，1600 个模块成功转换，生产产物生成完毕，无任何 TypeScript 报错或 Vite 告警。
- **构建产物 CSS 分析与检查**：
  - Directives 检查：对 `mock-ui/admin-ui/dist/assets/*.css` 与 `mock-ui/frontend-ui/dist/assets/*.css` 进行语法检索，确认已无任何未解析的 `@tailwind` 遗留规则。
  - 核心设计令牌与原子工具类：确认共享主题 `@theme` 变量已注入生效，核心色系（森林绿系列 `bg-forest`/`text-forest`、陶土色系列 `bg-terracotta`/`text-terracotta`、纸张底色与墨水文字色 `color-paper`/`color-ink`）与字体族（`--font-sans`、`--font-serif`、`--font-mono`）均被精确解析并输出有效 CSS。
  - 业务排版样式类：`admin-ui` 的 `.admin-markdown-preview` 及 `frontend-ui` 的 `.article-prose` 均完整编译保留，排版层级属性完备有效。
- **工作区代码与配置洁净度检查**：
  - 经全量文件排查，确认 `mock-ui/admin-ui` 与 `mock-ui/frontend-ui` 中均无任何 `postcss.config.js` 或 `tailwind.config.js` 残留文件。
- **项目文档同步**：
  - 更新项目根目录 `AGENTS.md`，将 Companion Web UIs 及前端技术栈规范明确同步标记为 `Tailwind CSS v4`。
- 验收标准已全部达成。
