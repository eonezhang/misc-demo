# 03: 样式令牌、展示原语与 ArticleCard 最小复制

**What to build:** 把读者前台当前实际使用的样式令牌与最小展示原语复制到 `@cms/portal-web`，改造 `ArticleCard` 为 Next 链接并移除阅读数展示；复制封面回退图。本工单只交付可被页面消费的展示层，不接数据。

**Blocked by:** 01 (Next.js 应用脚手架、工作区接线)

**Status:** resolved

## 范围

- [ ] 样式：
  - 以当前读者前台的真实来源复制：`web-ui/apps/theme-tokens.css` 与 `web-ui/apps/theme.css` → `apps/portal-web/styles/{tokens,theme}.css`。计划文档里的 `frontend-ui/src/styles/tokens.css` 已不存在（ADR-0014 迁移后令牌在 `web-ui/apps/`），这是源路径的事实修正，不改动共享文件本身。
  - `app/globals.css` 按 `tailwindcss → styles/tokens.css → styles/theme.css` 顺序导入，并从 `frontend-ui/src/styles/index.css` 复制读者端需要的 base 层与 `.article-prose` 长文排版（不复制后台专属样式）。
  - 不新造令牌、不建第三套 SSOT、不做主题切换器。
- [ ] 工具与展示原语（只复制实际会用到的）：
  - `lib/cn.ts`（clsx + tailwind-merge）。
  - `lib/format.ts`：`formatPublishedAt`、`articlePath`；**不要**复制 `formatViews`。
  - `lib/imageFallback.ts`：沿用 `articleFallbackImage`/`applyImageFallback`。
  - `components/ui/{Tag,Eyebrow,StatePanel,BrandMark}.tsx`：从 `frontend-ui/src/shared/ui` 复制并修正相对导入；依赖 `class-variance-authority`、`lucide-react`。
  - 不复制 toast `Notice`、交互式 `Pagination`、Redux/RTK 数据层、mock 数据、作者/统计/站点切换器。
- [ ] `components/ArticleCard.tsx`：
  - 从 `frontend-ui/src/entities/article/ui/ArticleCard.tsx` 复制；`react-router` 的 `Link` 换成 `next/link`。
  - 删除 `formatViews` 与阅读数展示，只保留日期；`SUBSCRIBED` 保留“订阅内容”标记。
  - 封面 `onError` 回退逻辑保留（因此组件为 `'use client'`；Next 仍会预渲染其首屏 HTML）。
  - 卡片链接使用站根相对路径 `/articles/{slug}`，经 Host 重写后公开 URL 不含 siteCode。
- [ ] `public/assets/images/thumb-{tech,culture,life,travel}-1794800697.svg`：从 `frontend-ui/public/assets/images` 原样复制四张回退占位图。
- [ ] 测试：`tests/presentation.test.ts` 覆盖 `formatPublishedAt`、`articlePath`、`articleFallbackImage` 的默认与分类匹配；不引入 DOM 测试框架。

## 验收

- [ ] `pnpm --filter @cms/portal-web test` 通过。
- [ ] `pnpm --filter @cms/portal-web typecheck`、`build` 通过。
- [ ] 组件与样式中不存在 `次阅读`、`formatViews`、`react-router`、mock 数据或硬编码统计。

## Comments

## Comments

- 已复制读者端令牌/主题、base/.article-prose、Tag/Eyebrow/StatePanel/BrandMark、ArticleCard（next/link、无阅读数）与四张封面回退图；未引入 RTK、mock 数据或站点切换器。
- 验证：presentation 5 测试通过；typecheck/build 通过；临时静态路由冒烟确认 `'use client'` 组件首屏 HTML 含标题/链接且无“次阅读”。后续 review 删除未使用的 Eyebrow 与 list variant。
