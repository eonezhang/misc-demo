# 01: 共享设计系统主题（SSOT）与架构决策记录（ADR）

**What to build:** 在前端根目录 `mock-ui/theme.css` 建立单一事实来源（SSOT）的共享设计系统主题层，使用 Tailwind CSS v4 原生 `@theme` 语法声明森林绿、陶土色、纸张/墨水中性色和跨平台字体族的完整超集设计令牌。同时编写并归档架构决策记录 `docs/adr/0014-webui-tailwind-css-v4-migration-and-shared-theme.md`，规范说明双端样式统一策略与 CSS-first 演进原则。

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [x] 在 `mock-ui/theme.css` 创建共享主题文件，使用 `@theme` 指令声明双端超集设计令牌：
  - 森林绿主色系：`--color-forest: #395e47`、`--color-forest-deep: #263b30`、`--color-forest-dark: #1e3025`、`--color-forest-light: #eaf1e7`、`--color-forest-soft: #eff5ed`
  - 陶土色辅助色系：`--color-terracotta: #bd826d`、`--color-terracotta-hover: #a8715d`、`--color-terracotta-soft: #f9eee9`
  - 纸张底色与墨水文字色：`--color-paper: #faf9f4`、`--color-ink: #263c2d`
  - 字体族：`--font-sans`（系统/中西文融合）、`--font-serif`（人文衬线/中西文融合）、`--font-mono`（等宽代码字体）
- [x] 编写并落地 `docs/adr/0014-webui-tailwind-css-v4-migration-and-shared-theme.md`，记录背景、技术选型（@tailwindcss/vite + CSS-first）、SSOT 策略、后果及后续扩展原则

## Comments

- 已创建 `mock-ui/theme.css` 作为前端设计系统单一事实来源（SSOT），使用 Tailwind CSS v4 原生 `@theme` 指令集中声明双端超集设计令牌（森林绿主色系、陶土辅助色系、纸张底色/墨水字色与中西文跨平台字体族）。
- 已编写并归档架构决策记录 `docs/adr/0014-webui-tailwind-css-v4-migration-and-shared-theme.md`，规范化记录了迁移背景、`@tailwindcss/vite` 原生插件选型、CSS-first 范式、SSOT 超集策略、业务排版类隔离规则与后续演进约束。
- 验收标准已全部达成。

