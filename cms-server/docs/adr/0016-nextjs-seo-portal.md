# 静态 SEO 前台：子域名路由与最小 SEO 闭环

Status: accepted

现有读者前台是纯 Vite SPA：首屏 HTML 不含 Article 的 Summary 与 Body，Title 只在运行时写入 `document.title`，搜索引擎与禁用 JavaScript 的 Visitor 无法索引 Site 的公开内容。后端已经通过匿名公开 API 提供 Site 的全部公开只读数据（`SiteConfig`、栏目导航、`HomepageLayout`/`HomepageModule`、Article 列表与详情、`SeoMetadata`/`EffectiveSeo`），缺的只是把这些数据渲染进静态 HTML 的载体。本文记录为此新增的独立 Next.js 应用（`@cms/portal-web`）在路由、缓存、术语与构建链上的决策与已知代价。

## 决策

- **一个子域名对应一个 Site，Host 解析集中在应用入口的重写层。**
  开发用通配 Nginx 把所有子域名转发到同一个 Next 应用；应用读取 `Host`，去端口、小写化后查询环境变量 `PORTAL_SITE_MAP` 得到 `siteCode`，把请求内部重写为以 `/{siteCode}` 开头的路径。未知 Host 直接返回 404。
  页面代码因此不读取 `headers()` 等请求上下文：缓存键落在重写后的静态路径上，ISR 才能按站点缓存。

- **`PORTAL_SITE_MAP` 必须在构建期存在。**
  站点静态参数由该映射生成，只有映射中的站点会被预渲染；新增站点需要先更新映射并重新构建。本期不做运行时自动发现，也不做逐请求的 Site 状态校验。

- **第一版只做最小 SEO 闭环。**
  覆盖 Site 首页、Article 详情、`sitemap.xml`、`robots.txt`、页面 metadata 与 Article/BreadcrumbList 结构化数据。首页与详情 `revalidate=300`，sitemap `revalidate=600`，sitemap 分页设 `maxPages=100` 防御；登录、订阅、账户等交互页继续留在 SPA。

- **接受 ISR 让 ViewCount 语义退化，公开页不显示阅读数。**
  后端每次收到详情请求且正文可读时都会自增 `ViewCount`（`PublicArticleQuery.detail()`），ISR 只减少调用次数，因此公开页面上的数字会低于 `GLOSSARY.md` 对 `ViewCount` 的定义。v1 不展示该数字，也不做客户端 AJAX 计数（会双重计数、需扩 CORS 白名单、把读接口当写接口用）。精确计数需要新增公开端点并从详情查询中移除自增，属于公开 API 与领域行为变更，须另立议题审批。

- **接受站点停用后的缓存可见窗口。**
  Host→Site 映射是静态配置，不感知 Site 在库中的启用状态。站点停用后，已缓存正文最多可见约 5 分钟（sitemap 约 10 分钟）。v1 不为逐请求状态校验放弃 ISR；生产化前若要消除该窗口，需要重新决策。

- **术语边界：这是同一个 Site 的公开只读视图，不是新领域概念。**
  文档统一称"静态 SEO 前台"，不新增 GLOSSARY 条目，也不使用 `portal` 指代 Site（`GLOSSARY.md` 已把 portal 列为 Site 的 Avoid 词）。该应用与读者 SPA 并存，是同一份数据的另一种渲染载体。

- **UI 先复制最小集，稳定后再抽到共享包。**
  复制必要的展示原语、ArticleCard、格式与回退工具、样式令牌与封面回退占位图；链接从 `react-router` 换成 Next 链接；不引入 Redux/RTK Query，不复制原型 mock 数据、伪造正文、硬编码统计与站点切换器。
  令牌以现有读者前台为源复制，是对 ADR-0014 "子项目禁止私有令牌" 意图的局部偏离：在抽取到 `packages/ui` 之前，新应用需要一份可独立构建的自有样式副本，不新建第三套 SSOT 语义。

- **Next 只在本应用引入 PostCSS。**
  Next 16 不支持 `@tailwindcss/vite`，因此 `@cms/portal-web` 使用 `postcss.config.mjs` 与 `@tailwindcss/postcss`。这是被显式记录的例外，两个既有 Vite 应用继续使用 Tailwind 原生 Vite 插件，构建约定不变（ADR-0014 仍然有效）。

- **开发期直连与公开静态资源不参与 Host 重写。**
  仅当 Host 为 `localhost` / `127.0.0.1` 且路径首段已经是映射中的 `siteCode` 时，proxy 原样放行，用于 `http://localhost:3000/huatian` 这类本地验证；其他 Host 一律严格按映射重写或返回 404。
  同时 `/assets/**` 与 `/favicon.ico` 在重写之前直接放行：封面回退占位图由本应用 `public/` 提供，与具体 Site 无关，必须对所有 Host 都能解析，否则会被改写成 `/{siteCode}/assets/...` 而 404。
  该绕过只服务本地开发；生产环境仍以通配子域名为唯一入口。

- **Nginx 通配配置仅用于开发验证。**
  新增独立监听端口的 catch-all server，转发公开 API、媒体路径与 Next，并透传原始 `Host`。不改生产部署配置、既有媒体 Nginx、编排文件中的既有服务、端口或镜像版本。

## 后果

- 搜索引擎与禁用 JavaScript 的 Visitor 能直接从首屏 HTML 读到 Title、Summary 与 FREE 文章的 Body；canonical 只在 `sitePublicBaseUrl` 已配置时生成，未配置时 sitemap 为空，避免指向占位地址。
- `AccessPolicy` 为 SUBSCRIBED 且 Visitor 无权利时只输出 Summary/Preview 与中性提示：不编造正文，不跨应用跳转到登录/订阅。
- 新增 Site 必须同步更新 `PORTAL_SITE_MAP` 并重新构建；映射中的 `siteCode` 拼错会让该 Host 静默落到未知站点 404，而不是运行时兜底。
- 缓存按 Site 与 Article 分标签（`site:{code}`、`article:{code}:{slug}`），一个站点的内容不会串到另一个站点；代价是站点停用与阅读数都只在 ISR 窗口粒度上反映。
- 工作区多了一条与 Vite 不同的构建链（Next + PostCSS），依赖 `next`、`@tailwindcss/postcss`、`postcss` 由 catalog 统一版本；生成物 `.next` 不进入格式检查与版本控制。
- 生产化前仍需补齐：真实 DNS/TLS 与生产 Nginx、逐请求站点状态校验（或明确接受缓存窗口）、精确阅读计数的独立议题。
