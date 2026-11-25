# 05: 文章详情页与订阅正文遮蔽

**What to build:** 实现 `/{siteCode}/articles/{slug}` 的静态可索引详情页：服务端读取公开详情，按 `bodyHtml` 渲染正文；被遮蔽时只输出摘要/预览与中性提示，不伪造正文、不显示阅读数、不跨应用跳转。复用 04 的 SEO 工具输出 metadata 与 JSON-LD。

**Blocked by:** 04 (站点布局、SEO 工具与首页模块渲染)

**Status:** resolved

## 范围

- [ ] `app/[siteCode]/articles/[slug]/page.tsx`：
  - `export const revalidate = 300`；`getArticle` 的 404 → `notFound()`，其他错误继续抛。
  - `generateMetadata` 使用 `articleMetadata(article, siteBaseUrl(config))`；需要同时读取站点配置判断 canonical 条件。
  - 渲染面包屑（首页 → 文章标题）、栏目名、标题、摘要、发布日期、标签、封面（缺失/裂图有回退）。
  - 正文：仅当 `bodyHtml` 存在时用 `.article-prose` 容器渲染；`bodyMarkdown` 不参与展示。
  - `bodyHtml` 缺失（SUBSCRIBED 且访客无权利）：输出 `preview`（等于 summary）与中性提示，例如“本文正文仅对订阅读者开放”，不提供登录/订阅跳转，不编造任何正文。
  - 不渲染 `views`，不发起客户端计数请求。
  - 输出 Article 与 BreadcrumbList JSON-LD。
- [ ] `components/ArticleCover.tsx`（client）：封面 `onError` 回退，复用 `articleFallbackImage`；无封面时不塌陷。
- [ ] `components/AccessNotice.tsx`（或等价）：中性、可访问的静态提示，不用 toast。
- [ ] 纯逻辑测试 `tests/articleView.test.ts`：给定有/无 `bodyHtml` 与 `accessPolicy`，判定可读正文与提示；被遮蔽结果不携带正文；不得把 `preview` 当正文。
- [ ] 不改后端、公开 API、领域行为。

## 验收

- [ ] `pnpm --filter @cms/portal-web test` 通过。
- [ ] `pnpm --filter @cms/portal-web typecheck`、`build` 通过。
- [ ] 详情 HTML 含标题/摘要/正文（FREE 时）、canonical（已配置时）与 JSON-LD；不含“次阅读”。
- [ ] 被遮蔽文章 HTML 不含伪造正文。

## Comments

## Comments

- 已实现详情页、面包屑、封面回退、`.article-prose` 正文、SUBSCRIBED 中性提示、Article/BreadcrumbList JSON-LD、`revalidate=300`；不渲染 views，不跳登录/订阅。
- 验证：articleView 6 测试通过（累计 64）；FREE 详情含正文/canonical/JSON-LD；SUBSCRIBED 详情无 article-prose、含中性提示；未知 slug/site 404。浏览器 onError 裂图未实测。
