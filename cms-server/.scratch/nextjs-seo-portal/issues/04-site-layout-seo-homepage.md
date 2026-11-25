# 04: 站点布局、SEO 工具与首页模块渲染

**What to build:** 用公开配置/导航 API 构建站点页头页脚，用公开首页 API 按 `modules[]` 顺序渲染真实 ArticleCard；实现首页 metadata、canonical/OG 与 JSON-LD 的纯逻辑，并用 Node 测试覆盖。

**Blocked by:** 02 (站点路由与公开 API 数据层), 03 (样式令牌、展示原语与 ArticleCard)

**Status:** resolved

## 范围

- [ ] `app/layout.tsx`：引入 `globals.css`，`lang="zh-CN"`，全站默认 metadata（不硬编码站点名）；`app/not-found.tsx` 提供中性 404。
- [ ] `app/[siteCode]/layout.tsx`：
  - 校验 `siteCode` 属于站点映射，否则 `notFound()`；`params` 按 Next 16 的异步形状处理。
  - 并行读取 `getSiteConfig` 与 `getNavigation`；任一失败按公开 API 错误策略处理（404→notFound，其他抛出）。
  - 渲染 `SiteHeader`（`siteName`、导航树）与 `SiteFooter`（`footerText`、`icpNumber`、`contactEmail`）；不渲染站点切换器与主题切换器。
  - 导航目标只使用本应用存在的路由：链接到首页对应模块锚点（如 `/#module-{columnCode}`），无对应模块时回首页；不生成会 404 的栏目/列表链接。
  - `generateMetadata` 输出站点级 title/description（`siteName`、`tagline`，缺省回退 `siteName`）。
- [ ] `components/SiteHeader.tsx`、`components/SiteFooter.tsx`、`components/SiteLayout.tsx`（或等价拆分）：只消费 API 数据，不复制 SPA 布局中的 mock 内容。
- [ ] `lib/seo.ts`（纯函数，便于测试）：
  - `siteBaseUrl(config)`：仅当 `configured.sitePublicBaseUrl === true` 且值非空时返回；否则 `null`。
  - `articleMetadata(article, base)` / `homeMetadata(config, base)`：title=`effectiveTitle || title`，description=`effectiveDescription || summary`，keywords 来自 `seo.keywords`；canonical 与 og:url 仅在 base 存在时生成；og:image 取 `seo.shareImageUrl || coverMediaUrl`。
  - `articleJsonLd(article, base)` 与 `breadcrumbJsonLd(article, base)`：Article（headline/description/datePublished/image/url/keywords）与 BreadcrumbList（首页 → 文章）；base 缺失时省略绝对 URL，不伪造 author/publisher 事实。
- [ ] `components/JsonLd.tsx`：以 `application/ld+json` 输出，转义 `<` 防脚本闭合。
- [ ] `app/[siteCode]/page.tsx`：
  - `export const revalidate = 300`；读取 `getHomepage`，按 `modules[]` 顺序渲染；模块内按 `items` 顺序渲染 `ArticleCard`（`banner` 可忽略，不做轮播）。
  - 模块标题优先用导航中的 `columnName`，否则用稳定的类型标签；空模块按 API 保证不会出现，仍做空数组防护。
  - 输出首页 metadata 与 JSON-LD（至少 WebSite/Breadcrumb 不臆造；若只实现 Article/Breadcrumb 规格，则首页只输出 metadata）。
  - 渲染 `id="module-{columnCode}"` 锚点。
- [ ] 测试 `tests/seo.test.ts`：标题/描述回退、base 未配置时无 canonical/og:url、分享图优先与封面回退、JSON-LD 字段与 base 缺失行为。

## 验收

- [ ] `pnpm --filter @cms/portal-web test` 通过。
- [ ] `pnpm --filter @cms/portal-web typecheck`、`build` 通过。
- [ ] 首页首屏 HTML 含真实标题/摘要与卡片（构建后或 dev 验证）。
- [ ] 不出现阅读数、mock 文章、虚构作者/统计。

## Comments

## Comments

- 已实现站点布局/页头页脚、首页按 `modules[]` 顺序渲染、空状态、`revalidate=300`、SEO metadata/JSON-LD 纯函数与模块标题/锚点 helpers。
- 验证：seo/homepage 测试通过（累计 47）；typecheck/build 通过；dev 冒烟：huatian 首页 200、h1「花田日和」、4 个模块与真实卡片、canonical/og:url 正确、无“次阅读”；demo-news 切换正常。首页 JSON-LD 按规格只做详情页 Article/BreadcrumbList。
