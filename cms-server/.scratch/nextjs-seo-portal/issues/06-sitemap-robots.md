# 06: sitemap.xml 与 robots.txt

**What to build:** 为每个站点生成公开文章 sitemap（含分页防御与 `lastModified`）与指向 sitemap 的 robots.txt；未配置 `sitePublicBaseUrl` 时 sitemap 为空，避免绝对地址错误。

**Blocked by:** 02 (站点路由与公开 API 数据层)

**Status:** resolved

## 范围

- [ ] `lib/sitemap.ts`（纯函数）：
  - `buildSitemap(baseUrl, articles, now?)`：base 为空返回空 `urlset`；首页 URL 与 `/articles/{encodedSlug}`；`lastModified = publishedAt`；XML 转义 `& < > " '`。
  - `MAX_PAGES = 100`；分页抓取在 `page + 1 >= totalPages` 时停止，`totalPages` 为 0 时只含首页；不无限循环。
- [ ] `app/[siteCode]/sitemap.xml/route.ts`：
  - 校验 siteCode 属于映射，否则 404；`export const revalidate = 600`。
  - 读取站点配置；仅当 `configured.sitePublicBaseUrl === true` 且值非空时生成内容，否则返回空 `<urlset>`。
  - 通过 `listArticles(siteCode, { page, size: 50 })` 分页抓取，最多 100 页；`Content-Type: application/xml; charset=utf-8`。
- [ ] `app/[siteCode]/robots.txt/route.ts`：
  - `User-agent: *` + `Allow: /`；仅当 base 存在时追加绝对 `Sitemap: {base}/sitemap.xml`（robots 的 Sitemap 必须是绝对 URL）；`text/plain; charset=utf-8`；同样校验站点映射。
- [ ] 测试 `tests/sitemap.test.ts`：空 base、URL 拼接与编码、`lastModified`、XML 转义、maxPages 防御（用假 fetch/假分页函数，不连网络）。
- [ ] 不改公开 API 契约与后端。

## 验收

- [ ] `pnpm --filter @cms/portal-web test` 通过。
- [ ] `pnpm --filter @cms/portal-web typecheck`、`build` 通过。
- [ ] 未配置 base 的站点返回空 sitemap；已配置站点含首页与文章 URL。

## Comments

## Comments

- 已实现 sitemap/robots 纯构建器与路由、`maxPages=100`、`revalidate=600`、未配置 base 时空 urlset、robots 仅在 base 存在时输出绝对 Sitemap；未知站点 404。
- 验证：sitemap 11 测试通过（累计 58）；huatian sitemap 12 个 URL（首页 + 11 篇），文章 lastmod=publishedAt；robots 含绝对 Sitemap；demo-news 不串站。后续 review 移除首页 lastmod。
