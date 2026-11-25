# 新增 Next.js SEO 前台模块（子域名 + Nginx）

## Context

`web-ui/apps/frontend-ui` 是纯 Vite SPA，首屏 HTML 无正文，只有运行时 `document.title`，爬虫无法索引。后端已经具备全部 SEO 数据（匿名公开 API、`SeoMetadata`/`EffectiveSeo`、`sitePublicBaseUrl`/`mediaAccessPrefix`），不需要改数据库或领域模型。

已确认的决策（2026-11-25 追问后定稿）：
1. **Nginx 通配路由**：所有子域名转到同一个 Next 应用；Next 读 Host 查 env 映射得到 siteCode，一域一站。
2. **第一版最小 SEO 闭环**：首页 + 文章详情 + sitemap/robots + metadata/JSON-LD；登录/订阅/账户等交互页留在 SPA。首页数据来自 `/api/public/sites/{code}/homepage`，按 `HomepageModule` 顺序渲染真实卡片，不硬编码"最新 N 篇"。
3. **UI 先复制最小集**到新应用，稳定后再抽到 `packages/ui`；不复用 RTK Query。令牌以 `frontend-ui/src/styles/{tokens,theme}.css` 为源复制；ADR-0016 显式记录 Next 必须用 PostCSS 的例外。
4. **文章详情用 ISR 缓存**（revalidate=300）：后端 `PublicArticleQuery.detail()` **每次收到请求都会 `recordView`**（`PublicArticleQuery.java:72-78`，正文可读时）；ISR 只减少调用次数，不把自增变成"首次渲染才发生"。接受 ViewCount 相对 `GLOSSARY.md:148` 定义偏低，v1 portal **不显示阅读数**，不做客户端 AJAX 计数（会双重计数、需扩 CORS 白名单、读接口带写副作用）；精确计数留作独立议题。
5. **Nginx 配置仅覆盖开发验证**，不改生产配置（仓库目前没有生产部署配置）。
6. **站点停用容忍 ISR 窗口**：静态 `PORTAL_SITE_MAP` 不感知 DB 启用状态；站点停用后缓存正文最多可见约 5 分钟（sitemap 约 10 分钟）。v1 不做逐请求状态校验，作为已知限制写入 ADR-0016。
7. **术语边界**：新应用是同一个 Site 的公开只读视图的另一种渲染载体，不新增领域概念，不往 `GLOSSARY.md` 加 "portal site"/"SEO" 条目；文档统一用"静态 SEO 前台"，避免把 portal 当作 Site 的同义词（`GLOSSARY.md:15` 将 portal 列为 Site 的 Avoid 词）。
8. **交互边界**：SUBSCRIBED 文章只输出标题/摘要与中性提示；v1 不跨应用跳 SPA、不带 `?site=<code>`。
9. **配置改动取最小必要集**：只把失效引用 `./apps/portal` 改为 `./apps/portal-web`；另两个失效引用（`packages/utils`、`packages/component`）不在本次范围；`.prettierignore` 加 `.next`。
10. **封面回退图**：连同 `imageFallback.ts` 复制 `frontend-ui` 里的四张 `thumb-*.svg` 作为 portal 自有占位资源（不新造素材、不做设计工作）。

## 架构与路由

### Nginx（新增，仅 dev）

- 新增 `docker/nginx-portal.conf`：一个 catch-all `server { listen 80; server_name _; }`，三段 location：
  - `/api/` → `proxy_pass http://host.docker.internal:38080;`（原样透传路径与 Host）
  - `/uploads/` → `proxy_pass http://cms-dev-nginx:80/;`（去 `/uploads/` 前缀，与 Vite 现有 rewrite 语义一致）
  - `/` → `proxy_pass http://host.docker.internal:3000;` + `proxy_set_header Host $host;`（**必须传原始 Host**，Next 靠它识别站点）
- 修改 `docker-compose.dev.yml`：新增 `cms-dev-portal-nginx`（`nginx:1.27-alpine`，宿主 **8082:80**，挂载上述 conf 只读，`extra_hosts: ["host.docker.internal:host-gateway"]`）。
- **不动** `docker/nginx.conf`、8081 媒体 nginx、`docker-compose.yml`、后端代码、任何端口/镜像版本。`docs/operations.md` 里三条刻意保留的风险保持不变（路径不是 `docs/ops`）。

### Next 内部路由（关键：用 proxy 重写保证 ISR 生效）

若直接在页面里读 `headers()` 会把路由标记为动态并取消 ISR。因此：

- 新增 `web-ui/apps/portal-web/proxy.ts`（Next 16 用 `proxy.ts` 取代 `middleware.ts`）：读 `Host`，去端口、小写化，查 env `PORTAL_SITE_MAP`（JSON，如 `{"huatian.example.test":"huatian","demo-news.example.test":"demo-news"}`），把请求重写为 `/{siteCode}{pathname}`；未知 host 直接返回 404。`matcher` 排除 `/_next`、`favicon.ico`。
- 页面放在动态段下：`app/[siteCode]/page.tsx`、`app/[siteCode]/articles/[slug]/page.tsx`。用 `generateStaticParams()` 从 `PORTAL_SITE_MAP` 生成站点列表，`export const dynamicParams = false` 让未知站点 404。
- 这样缓存键是重写后的静态路径，ISR 才能按站点/文章缓存；页面本身不读 `headers()`。

## 新应用结构 `web-ui/apps/portal-web/`

```
package.json                    # name: @cms/portal-web
next.config.ts / postcss.config.mjs / tsconfig.json
proxy.ts                        # host → /{siteCode} 重写
app/
  layout.tsx                    # 引入样式 + SiteLayout
  globals.css                   # @import tailwindcss + 复制的 tokens.css/theme.css + base/components 层
  [siteCode]/page.tsx           # 首页（revalidate=300）
  [siteCode]/articles/[slug]/page.tsx  # 文章详情（revalidate=300）
  [siteCode]/sitemap.xml/route.ts      # revalidate=600
  [siteCode]/robots.txt/route.ts
  not-found.tsx
public/assets/images/thumb-*.svg  # 封面回退占位图（复制）
lib/{site.ts,api.ts,types.ts,seo.ts,cn.ts}
styles/{tokens.css,theme.css}   # 从 frontend-ui/src/styles 复制
components/
  ArticleCard.tsx               # 复制，react-router Link → next/link
  SiteLayout.tsx / SiteHeader.tsx / SiteFooter.tsx  # 重写，数据来自 API
  ui/{Eyebrow,Tag,LoadingState,Notice,Pagination,Card,...}  # 最小展示原语
```

**复制边界**：可复制 `entities/article/ui/ArticleCard.tsx`、`shared/ui/*` 原语、`lib/cn.ts`、`entities/article/lib/{format,imageFallback}.ts`，以及 `frontend-ui/public/assets/images/thumb-{tech,culture,life,travel}-1794800697.svg` 四张回退图（决策 10：作为 portal 自有占位资源，不新造素材）。**禁止复制** `pages/home/model/mockData.ts` 的 `SHOWCASE_ARTICLES`、`entities/content/model/contentData.ts` 的 `AUTHORS`、`ArticleDetailView.tsx:97-122` 伪造正文、首页硬编码统计与站点切换器。文章正文只渲染 API 返回的 `bodyHtml`；SUBSCRIBED 被遮蔽时（该字段不存在）只输出标题/摘要与中性提示，不编造内容，也不跨应用跳转到 SPA 登录/订阅。页头导航用 `/navigation` API 渲染，页脚用 `/config` 的 `footerText`/icpNumber/contactEmail；v1 不做主题切换器。

复制 `ArticleCard` 时**删除阅读数展示**：`formatViews` 在 ISR 下的数字不再满足 `GLOSSARY.md:148` 的定义（见决策 4），不把偏低值呈现给读者。封面回退沿用 `imageFallback.ts` 的 `onError` 逻辑，四张 SVG 从 `frontend-ui/public/assets/images` 复制到 portal 的 `public/assets/images`；它们只作占位，不代表真实文章内容。

令牌以 `frontend-ui/src/styles/tokens.css`/`theme.css` 为源复制，不新造令牌、不建第三套 SSOT；这是对 ADR-0014"子项目禁止私有令牌"意图的局部偏离，须在 ADR-0016 中显式记录。Next 16 不支持 `@tailwindcss/vite`，因此 `postcss.config.mjs` + `@tailwindcss/postcss` 仅用于 portal-web，不改动两个 Vite 应用的构建链。

## 数据与 SEO

- 首页数据源：`GET /api/public/sites/{code}/homepage`，按 `modules[]` 顺序渲染 `HomepageModule` 的真实文章卡片（决策 2）；不复用 SPA 的 mock/home 数据。
- `lib/api.ts`：服务端 `fetch`，基址 `PORTAL_API_BASE_URL`（如 `http://localhost:38080`，不暴露浏览器）；`next: { revalidate, tags: ['site:'+code, 'article:'+code+':'+slug] }`；非 2xx 抛 `PublicApiError`，404 → `notFound()`。
- `lib/types.ts` 按后端真实形状定义：文章详情 `seo={title,description,keywords,shareImageUrl,effectiveTitle,effectiveDescription}`；`bodyHtml?`/`bodyMarkdown?` 可选（遮蔽时字段不存在）；`PublicSiteConfigResponse={siteCode, values, configured}`；首页 `PublicHomepageResponse={modules:[{type,columnCode,includeChildren,items:[summary]}]}`。**不要照搬 SPA 里错误的 `effectiveSeo`/`canonicalUrl`/`ogImageUrl` 类型**。列表/详情的阅读数字段存在但不渲染（决策 4）。
- `lib/seo.ts`：title=`effectiveTitle || title`，description=`effectiveDescription || summary`，keywords 用 `seo.keywords`；canonical/og:url 仅在 `configured.sitePublicBaseUrl === true` 时拼 `${values.sitePublicBaseUrl}/articles/${slug}`，否则省略（spec §260）；og:image 取 `seo.shareImageUrl || coverMediaUrl`。JSON-LD 输出 `Article` + `BreadcrumbList`。
- `sitemap.xml`：分页 `GET /articles?page=n&size=50` 直到 `page >= totalPages`（设 `maxPages=100` 防御），用 `sitePublicBaseUrl` 拼首页与各文章 URL，`lastModified=publishedAt`；未配置 baseUrl 时该站返回空 sitemap。`robots.ts` 允许全部并指向 sitemap。

## Workspace 接线

- `pnpm-workspace.yaml` catalog 增加 `next`（16.4.x，兼容 React 19.3 / Node 24）、`@tailwindcss/postcss`、`postcss`。**先按 catalog 现有 `typescript: 7.0.2` 试装**；若 Next 类型插件不兼容，只给 portal-web 加独立 catalog 条目（如 `typescript-next`），不改现有应用版本。`.npmrc` 的 `only-built-dependencies=esbuild` 先不动，安装时若报告 SWC 原生包被拦截再按需加白名单。
- `web-ui/package.json` 增加 `dev:portal-web`；`nx.json` 的 build outputs 增加 `{projectRoot}/.next`；`.prettierignore` 增加 `.next`（否则 `format:check` 会扫描生成物）。根 `tsconfig.json` 当前有 **3 个**失效引用（`:4` `packages/utils`、`:5` `packages/component`、`:7` `apps/portal`），本次**只**把 `./apps/portal` 改为 `./apps/portal-web`，其余两个不在范围（决策 9）。
- 遵循 `tsconfig.base.json` 的严格约束：全量 `import type`、不用枚举/参数属性。
- 新增 `docs/adr/0016-nextjs-seo-portal.md`（0016 是下一个可用编号）。采用 `Status: accepted` + `## 决策` / `## 后果` 格式（与 0015 的 Status 行、0014 的中文章节名一致；仓库 ADR 格式不统一，不强行翻新旧文）。记录：子域名路由、ISR 与 ViewCount 语义退化且不显示阅读数、站点停用缓存窗口、术语边界、UI 先复制后抽包与令牌复制偏离、Next 的 PostCSS 例外、dev-only Nginx。

## 实施阶段与验证

**A 脚手架与接线**：建包与配置、catalog/scripts/tsconfig/nx、ADR。
验证：`cd web-ui && pnpm install && pnpm --filter @cms/portal-web typecheck && pnpm build`。

**B 最小渲染**：复制 CSS/原语/ArticleCard（去掉 `formatViews`），重写 SiteLayout，跑通首页 SSR 与 `/homepage` 模块渲染。
验证：`pnpm --filter @cms/portal-web dev`，`curl -s http://localhost:3000/huatian | grep -o '<h1'` 确认标题在 HTML 里（非空壳）；首页按 API 返回的 `modules[]` 顺序输出卡片，不出现阅读数字段。

**C 数据层与 SEO**：接入 proxy/api/types/seo/sitemap/robots，替换容器数据。
验证：`curl -s http://localhost:3000/huatian/articles/<slug> | grep -o 'rel="canonical"\|application/ld+json'`；`curl -s http://localhost:3000/huatian/sitemap.xml | head`；直连未知站点 `curl -s -o /dev/null -w '%{http_code}' http://localhost:3000/unknown` 应为 404；`curl -s http://localhost:3000/huatian/articles/<slug> | grep -o '次阅读'` 应为空（决策 4）。

**D Nginx 与多站点**：加 conf/compose，起后端 dev（5433/6380）与 Next dev。
验证：
```
docker compose -f docker-compose.dev.yml config --quiet
docker compose -f docker-compose.dev.yml up -d cms-dev-portal-nginx
curl -sS -H 'Host: huatian.example.test' http://localhost:8082/ | grep -o '<h1'
curl -sS -H 'Host: huatian.example.test' http://localhost:8082/api/public/sites/huatian
curl -sS -o /dev/null -w '%{http_code}\n' -H 'Host: unknown.example.test' http://localhost:8082/   # 404
```
切换 `Host: demo-news.example.test` 确认返回对应站点内容（同一 Next 应用）。

**E 回归**：`pnpm lint && pnpm typecheck && pnpm build`，确认 SPA/admin 不受影响；核对默认 profile 无敏感日志。

## 假设与开放项

- dev 用 `*.example.test` Host 头验证，无需真实 DNS/TLS；`PORTAL_SITE_MAP` 在 dev 映射 huatian / demo-news / demo-travel。
- dev 种子里的 `sitePublicBaseUrl` / `mediaAccessPrefix` 可能指向外部 https 域名：canonical 正确指向该域名，但本地图片可能裂图——接受（与既有运维风险一致）。
- ISR 下 ViewCount 会低于真实读者数：后端**每次**收到详情请求都会计数（`PublicArticleQuery.java:72-78`），ISR 只减少调用次数。已接受；portal 不显示该数字。曾评估"静态页加载后 AJAX 重取详情计数"，因会双重计数、需扩 `CMS_CORS_ALLOWED_ORIGINS` 白名单、且把读接口当写接口用而放弃；未来若要精确计数需新增后端端点并从 `detail()` 移除自增（公开 API + 领域行为变更，另行审批）。
- 站点停用后缓存正文最多可见约 5 分钟（sitemap 约 10 分钟）：`PORTAL_SITE_MAP` 是静态映射，不感知 DB 启用状态；v1 不做逐请求校验，生产化前单独决策。
- 本次不做生产部署配置；新增站点需同时更新 `PORTAL_SITE_MAP`（dev 验证阶段）。

## 关键文件

- `docker/nginx-portal.conf`（新增）、`docker-compose.dev.yml`
- `web-ui/apps/portal-web/proxy.ts`、`lib/site.ts`、`lib/seo.ts`、`app/[siteCode]/articles/[slug]/page.tsx`、`public/assets/images/thumb-*.svg`（复制）
- `web-ui/pnpm-workspace.yaml`、`web-ui/package.json`、`web-ui/nx.json`、`web-ui/tsconfig.json`
- `docs/adr/0016-nextjs-seo-portal.md`（新增）
