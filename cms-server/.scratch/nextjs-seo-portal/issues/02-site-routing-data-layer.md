# 02: 站点路由与公开 API 数据层

**What to build:** 在 `@cms/portal-web` 内实现 Host→siteCode 的集中解析、`proxy.ts` 重写、按后端真实响应定义的 TypeScript 类型、服务端公开 API 客户端与缓存标签；用 Node 原生测试覆盖纯逻辑。

**Blocked by:** 01 (Next.js 应用脚手架、工作区接线)

**Status:** resolved

## 范围

- [ ] `lib/site.ts`（纯逻辑优先）：
  - `normalizeHost(raw)`：去端口、小写、去尾部点、trim；空值返回空串。
  - `parseSiteMap(raw)`：解析 `PORTAL_SITE_MAP` JSON（`{ "host": "siteCode" }`），键统一规范化并小写；格式错误时安全降级为空映射并输出一次错误日志，不崩溃。
  - `resolveSiteCode(host, map)`、`siteCodes(map)`。
  - 模块级读取 `process.env.PORTAL_SITE_MAP` 仅供应用使用；解析函数保持可注入，便于测试。
- [ ] `proxy.ts`（Next 16 约定；实现前用已安装的 Next 类型确认导出形状）：
  - 读取原始 `Host`，规范化后查映射；命中则把 `/`、`/articles/x` 等重写为 `/{siteCode}`、`/{siteCode}/articles/x`；未命中返回 404。
  - 为了让计划中的直连验证 `http://localhost:3000/{siteCode}/...` 可用：仅当 Host 是 `localhost`/`127.0.0.1`（可含端口）且路径已以已知 siteCode 开头时原样放行；其他 host 一律严格映射。此开发便利写入应用 README/ADR 的备注。
  - `matcher` 排除 `/_next`（含 static/image）与 `favicon.ico`；不把页面标记为动态。
- [ ] `lib/types.ts` 按后端真实 DTO 定义（不要照搬 SPA 的错误 SEO 形状）：
  - `AccessPolicy = 'FREE' | 'SUBSCRIBED'`；`PublicTag { id: number; name: string }`。
  - `PublicArticleSummary`：`slug,title,summary,columnCode,tags,publishedAt,views,accessPolicy,coverMediaUrl,banner?`。
  - `PublicArticleDetail`：额外 `preview,columnName,seo`；`bodyHtml?`/`bodyMarkdown?` 可选（被遮蔽时字段不存在）；`seo { title,description,keywords,shareImageUrl,effectiveTitle,effectiveDescription }`。
  - `PageResponse<T> { items,total,page,size,totalPages }`；`NavigationNode { code,name,children }`；`PublicSiteConfigResponse { siteCode, values, configured }`（`values` 覆盖十二个键，未配置为 null/空数组）；`PublicHomepageResponse { modules: { type,columnCode,includeChildren,items }[] }`。
- [ ] `lib/api.ts`：
  - 服务端 `fetch`，基址只来自 `PORTAL_API_BASE_URL`（服务端环境变量），不得暴露给浏览器；默认超时（如 `AbortSignal.timeout(5000)`）。
  - `getSiteConfig(siteCode)`、`getNavigation(siteCode)`、`getHomepage(siteCode)`、`getArticle(siteCode, slug)`、`listArticles(siteCode, { page, size })`。
  - 每次请求带 `next: { revalidate, tags }`；首页/详情 300，列表给 sitemap 用 600，标签含 `site:{code}`，详情额外 `article:{code}:{slug}`。
  - 非 2xx 抛 `PublicApiError`（含状态码与 URL）；提供可测试的 `isNotFound(error)`。页面层负责把 404 映射为 `notFound()`，其他错误继续抛。
- [ ] `app/[siteCode]/page.tsx` 增加 `generateStaticParams()`（来自站点映射）与 `export const dynamicParams = false`；页面内容仍为占位（04 负责真实渲染）。
- [ ] `.env.development`（提交，仅开发默认值）：
  - `PORTAL_API_BASE_URL=http://localhost:38080`
  - `PORTAL_SITE_MAP={"huatian.example.test":"huatian","demo-news.example.test":"demo-news","demo-travel.example.test":"demo-travel"}`
- [ ] 测试：`tests/site.test.ts`（Host 去端口/大小写/尾部点、映射解析、未知 Host、坏 JSON 降级、localhost 直连判定）与 `tests/api.test.ts`（URL 拼接、404 映射、非 404 错误、超时/网络错误包装）。使用 `node:test` + 现有 `web-ui/scripts/ts-test-loader.mjs`；`package.json` 增加 `test` 脚本。

## 验收

- [ ] `pnpm --filter @cms/portal-web test` 通过。
- [ ] `pnpm --filter @cms/portal-web typecheck`、`build` 通过。
- [ ] 纯逻辑测试不依赖 Docker、真实后端或 Next 运行时。

## Comments

## Comments

- 已实现 Host 规范化/映射、`proxy.ts` 重写与未知 Host 404、后端真实公开 API 类型、服务端 fetch 客户端、`generateStaticParams`/`dynamicParams=false` 与 `.env.development`。
- `localhost`/`127.0.0.1` 且路径首段为已知 siteCode 时直连放行（仅开发）；ADR-0016 已记录该边界。
- 验证：portal-web tests 27 通过（后续累计 72）；typecheck/build 通过；Next dev 下 Host 切换、未知 Host 404、直连 200 已验证。无后端改动。
