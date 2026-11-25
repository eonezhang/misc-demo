# 静态 SEO 前台（Site 公开只读视图）— 实现规格 (Spec)

Status: ready-for-agent

## Problem Statement

现有读者前台是纯 Vite SPA：首屏 HTML 没有 Article 的 Summary 或 Body，标题只在运行时写入 `document.title`，搜索引擎与禁用 JavaScript 的 Visitor 拿不到正文，Site 的公开内容因此无法被索引。

后端已经把 Site 的全部公开只读数据通过匿名公开 API 提供（`SiteConfig`、栏目导航、`HomepageLayout`/`HomepageModule`、Article 列表与详情、`SeoMetadata`/`EffectiveSeo`），但缺少一个把这些数据渲染进静态 HTML 的载体。当前还有一个现实约束：Site 之间内容互不可见，每个 Site 需要干净且可预测的公开地址。

用户面临的问题因此是：在不改动 Domain、数据库、公开 API 与现有 SPA 的前提下，让每个 Site 都有一份可被爬虫读取、带规范链接与结构化数据的公开 HTML 视图。

## Solution

新增一个独立的 Next.js 应用（包名 `@cms/portal-web`），作为同一个 Site 的公开只读视图的另一种渲染载体——不是新的领域概念，也不替代现有 SPA：

1. **一域一站**：所有子域名由开发用 Nginx 通配转发到同一个 Next 应用；应用读 Host（去端口、小写化）查环境变量映射得到 `siteCode`，把请求内部重写为带 `siteCode` 的路径。未知 Host 返回 404。缓存键落在重写后的静态路径上，页面本身不读取请求头，从而保住 ISR。
2. **最小 SEO 闭环**：Site 首页、Article 详情、`sitemap.xml`、`robots.txt`、页面 metadata 与 JSON-LD。首页按公开 homepage API 返回的 `HomepageModule` 顺序渲染真实 Article 卡片；Article 详情只渲染 API 返回的 Body。
3. **缓存策略**：首页与详情 `revalidate=300`，sitemap `revalidate=600`，sitemap 分页设 `maxPages=100` 防御；按站点与文章设置缓存标签。
4. **SEO 正确性**：标题取 `EffectiveSeo` 回退后的标题，描述取回退后的描述或 Summary，关键词来自 Article 的 SEO 字段；canonical/og:url 只在 `sitePublicBaseUrl` 已配置时生成；og:image 优先分享图，否则用 CoverImage；JSON-LD 输出 Article 与 BreadcrumbList。
5. **UI 最小复制**：复制必要的展示原语、ArticleCard、工具函数、主题样式与四张封面回退占位图；把 `react-router` 链接换成 Next 链接；不引入 SPA 的数据层、mock 数据、伪造正文、硬编码统计或站点切换器。
6. **交互边界**：`AccessPolicy` 为 SUBSCRIBED 且 Visitor 无权利时，只输出 Summary/Preview 与中性提示，不编造正文、不跨应用跳转到登录/订阅。
7. **开发验证用 Nginx**：新增独立监听端口的通配配置，只覆盖开发验证；不改生产部署配置、后端代码、既有 Nginx、镜像版本或端口。
8. **显式记录偏离**：用 ADR-0016 记录子域名路由、ISR 与 ViewCount 语义退化、站点停用缓存窗口、术语边界、UI 复制与令牌复制偏离、Next 引入 PostCSS 的例外、dev-only Nginx。

## User Stories

1. 作为 Visitor，我希望在静态前台的首屏 HTML 里直接看到 Article 的标题与 Summary，以便无需执行 JavaScript 也能了解文章内容。
2. 作为 Visitor，我希望 FREE 文章的 Body 随首屏 HTML 一起返回，以便阅读不被脚本加载阻断。
3. 作为 Visitor，我希望卡片与详情只展示后端真实数据，以便不会看到原型阶段残留的虚构文章、作者或统计数字。
4. 作为 Visitor，我希望 `AccessPolicy` 为 SUBSCRIBED 的文章给出清晰的中性提示，以便理解正文为何不可见。
5. 作为 Visitor，我希望订阅受限文章不会被悄悄塞进假正文，以便不会被误导以为已经读到完整内容。
6. 作为搜索引擎爬虫，我希望抓取到的 HTML 含 Article 正文，以便页面可以被索引。
7. 作为搜索引擎爬虫，我希望每篇 Article 有 canonical 链接，以便重复 URL 不会被当成不同内容。
8. 作为搜索引擎爬虫，我希望页面有 `metadata` 与 Article/BreadcrumbList 结构化数据，以便搜索结果展示更准确。
9. 作为搜索引擎爬虫，我希望 `robots.txt` 指向 `sitemap.xml`，以便高效发现全部公开文章。
10. 作为站点运营者，我希望每个 Site 通过独立子域名访问，以便公开地址干净且与内容归属一致。
11. 作为站点运营者，我希望未知或拼错的子域名返回 404，以便不会暴露不存在的 Site。
12. 作为站点运营者，我希望 canonical 只在 `sitePublicBaseUrl` 已配置时生成，以便不会出现指向占位地址的规范链接。
13. 作为站点运营者，我希望 `sitemap.xml` 覆盖当前 Site 的公开 Article，以便搜索引擎能发现完整内容。
14. 作为站点运营者，我希望 `sitePublicBaseUrl` 未配置时 sitemap 为空，以便不会生成错误的绝对地址。
15. 作为站点运营者，我希望 sitemap 的 `lastModified` 使用 Article 的发布时间，以便爬虫判断更新新鲜度。
16. 作为站点运营者，我希望首页按 `HomepageModule` 的顺序呈现内容，以便前台版式与后台编排一致。
17. 作为站点运营者，我希望页头导航来自公开导航 API、页脚来自 `SiteConfig`，以便站点信息只需在后台维护一次。
18. 作为 Visitor，我希望文章卡片在封面缺失或裂图时有稳定占位，以便版式不会塌陷。
19. 作为多站点使用者，我希望同一套应用服务多个 Site，以便新增 Site 不需要部署新实例。
20. 作为开发者，我希望 host→siteCode 的解析集中在应用入口层，以便页面代码不需要感知请求上下文。
21. 作为开发者，希望页面不读取请求头，以便 ISR 不被降级为逐请求渲染。
22. 作为开发者，我希望缓存按 Site 与 Article 分键，以便一个站点的内容不会串到另一个站点。
23. 作为开发者，我希望详情接口的非 2xx 被映射为 404 或明确失败，以便错误不会被渲染成空白成功页。
24. 作为开发者，我希望类型按后端真实响应定义，以便不会把 SPA 里错误的 SEO 字段形状带进新应用。
25. 作为开发者，我希望不复用 RTK Query 与 Redux，以便静态渲染链保持轻量。
26. 作为开发者，我希望 UI 先复制最小集、稳定后再抽到共享包，以便前期投入可控。
27. 作为开发者，我希望样式令牌以现有读者前台为源复制，以便视觉一致且不新造设计变量。
28. 作为开发者，我希望 Next 引入 PostCSS 作为被显式记录的例外，以便不误以为 Vite 应用的构建约定被推翻。
29. 作为开发者，我希望 workspace 接线只做本次必需改动，以便不扩大回归面。
30. 作为开发者，我希望 `.next` 产物不被格式检查扫描，以便本地校验不会因生成物失败。
31. 作为开发者，我希望 ADR 记录本次偏离与已知限制，以便后来者理解为什么这样设计。
32. 作为开发者，我希望开发用 Nginx 通过 Host 头验证多站点，以便无需真实 DNS 与 TLS。
33. 作为开发者，我希望 `/uploads/` 的转发语义与现有 Vite 代理一致，以便媒体路径行为可预测。
34. 作为开发者，我希望不显示阅读数，以便不会呈现一个与领域定义不符的偏低数字。
35. 作为开发者，我希望不做客户端计数请求，以便不引入双重计数、CORS 白名单扩张和读接口的写副作用。
36. 作为维护者，我希望不动三条刻意保留的运维风险，以便本次改动不"顺手修掉"已接受的代价。
37. 作为维护者，我希望接受站点停用后的短时缓存可见窗口，以便不为状态校验放弃 ISR。
38. 作为维护者，我希望不新增领域词汇或术语条目，以便 Site 的既有语言边界保持清晰。
39. 作为 QA，我希望纯逻辑可用现有 Node 测试方式覆盖，以便不引入新测试框架。
40. 作为 QA，我希望 HTTP 冒烟验证真实 HTML 输出，以便确认爬虫拿到的是有正文的页面。
41. 作为 QA，我希望工作区回归确认现有两个前端应用不受影响，以便本次新增是隔离的。
42. 作为未来的开发者，我希望精确阅读计数作为独立议题，以便本次不扩大公开 API 与领域行为。

## Implementation Decisions

- **模块边界**：新增独立 Next.js 应用（`@cms/portal-web`），与现有读者 SPA、后台 SPA 并存；通过 Host 映射暴露同一个 Site 的公开只读视图。后端、Domain、数据库、Flyway 迁移、公开 API 契约均不变。
- **路由与缓存**：Host 解析集中在应用入口的重写层；重写目标为带 `siteCode` 的内部路径；站点列表来自环境变量映射并用于静态参数生成，未知站点返回 404。页面不读取 `headers()` 等请求上下文，以保证 ISR 生效。首页与详情缓存窗口 300 秒，sitemap 600 秒。
- **数据读取**：服务端 `fetch` 匿名公开 API，基址只存在于服务端环境；按响应状态区分 404 与其他失败；按 Site 与 Article 设置缓存标签。首页数据源为公开 homepage API，按模块顺序渲染真实卡片。
- **类型契约**：按后端真实响应定义文章详情、站点配置、首页模块、导航与分页类型。`bodyHtml`/`bodyMarkdown` 在正文被遮蔽时字段不存在；SEO 字段名为 `effectiveTitle`/`effectiveDescription`/`shareImageUrl`/`keywords` 等，不沿用 SPA 中的错误命名。列表与详情里的阅读数字段存在但不渲染。
- **SEO 输出**：标题/描述走 `EffectiveSeo` 回退；canonical 与 og:url 只在 `sitePublicBaseUrl` 配置标记为真时生成；og:image 取分享图或封面；JSON-LD 输出 Article 与 BreadcrumbList；未配置 baseUrl 的 Site 返回空 sitemap。
- **可见性**：SUBSCRIBED 且 Visitor 无权利时不返回正文，只输出 Summary/Preview 与中性提示；不伪造 Body，不提供跨应用登录/订阅跳转。
- **ViewCount 语义**：后端每次收到详情请求且正文可读都会计数；ISR 只减少调用次数。接受公开页面的 ViewCount 低于实际读者数，v1 不展示该数字，也不做客户端 AJAX 计数。精确计数需要新增公开端点并从详情查询中移除自增，属于公开 API + 领域行为变更，另行审批。
- **站点停用的缓存窗口**：Host→Site 映射是静态配置，不感知 Site 是否启用；Site 停用后缓存正文最多可见约 5 分钟（sitemap 约 10 分钟）。v1 不做逐请求状态校验，作为已知限制写入 ADR。
- **UI 复用边界**：复制必要展示原语、ArticleCard、格式与回退工具、样式令牌；链接改为 Next 链接；封面回退图作为新应用自有占位资源复制。禁止复制原型 mock 数据、虚构正文、硬编码统计与站点切换器；不引入 Redux/RTK Query。样式令牌以现有读者前台为源复制，是对 ADR-0014"禁止子应用私有令牌"意图的局部偏离；Next 不支持 Vite 原生 Tailwind 插件，因此仅新应用引入 PostCSS 与 Tailwind 的 PostCSS 插件。
- **工作区接线**：catalog 增加 Next、PostCSS 与 Tailwind 的 PostCSS 插件；先兼容现有 TypeScript 版本，不兼容时只为新应用加独立条目，不改其他应用版本；新增开发脚本；构建输出包含 `.next`；格式检查忽略 `.next`；根 TypeScript 配置只修复指向不存在应用的那个引用，另外两个失效引用不在本次范围。
- **开发拓扑**：新增仅用于开发的通配 Nginx 监听端口，转发公开 API、媒体路径与 Next；必须透传原始 Host；媒体路径的 rewrite 语义与现有 Vite 代理一致。不改生产配置、既有媒体 Nginx、编排文件、后端代码、端口或镜像版本。
- **术语**：不新增 GLOSSARY 条目；文档用"静态 SEO 前台"描述本次交付形态，明确它是同一个 Site 的公开只读视图，避免把新应用当作 Site 的同义词。
- **ADR**：新增 0016，采用 `Status: accepted` 与中文章节名，记录路由、ISR 与阅读数退化、停用缓存窗口、术语边界、UI 复制与令牌偏离、PostCSS 例外、dev-only Nginx。

## Testing Decisions

- **什么样的测试算好测试**：只断言外部可观察行为（给定 Host 得到哪个 Site、给定 API 响应得到什么 HTML/metadata/sitemap、被遮蔽时不输出假正文与阅读数），不断言内部函数如何拼接、不 mock 领域层；能复用现有 seam 就不新建框架。
- **纯逻辑 seam（新增）**：在新应用内用 Node 原生测试加载器运行 `tests/*.test.ts`，覆盖 Host 规范化与站点映射/未知 Host、SEO 元数据与 JSON-LD 生成、canonical 的条件、sitemap URL 拼接与分页上限、API 错误到 404 的映射、被遮蔽正文不输出。先例：`web-ui/apps/frontend-ui/tests/portalContent.test.ts` 与 `web-ui/apps/admin-ui/tests/articleDraftWorkspace.test.ts`（均使用 `node:test` + TypeScript 加载器）。
- **HTTP 冒烟 seam（沿用计划）**：对 Next 开发服务与开发 Nginx 发 curl，断言首屏 HTML 含真实标题与正文、含 canonical/JSON-LD、sitemap 有内容、未知站点 404、页面不含阅读数字样、Host 切换返回对应 Site 内容。沿用现有手动验证步骤，不引入 E2E 框架。
- **工作区回归 seam**：在 workspace 根运行 lint、typecheck、build，确认既有读者 SPA 与后台 SPA 不受影响。
- **不测试的 seam**：后端未改动，故不新增 Java HTTP seam 测试；不改动公开 API，故不新增 API 契约测试；交互页不在范围，故不做登录/订阅流程测试。

## Out of Scope

- 后端 Domain、数据库、Flyway 迁移、公开 API 契约变更；精确阅读计数端点与把自增从详情查询中移除。
- 客户端 AJAX 计数、CORS 白名单扩展、阅读数在公开页面上的展示。
- 登录、订阅、账户等交互页，以及从静态前台跳转到 SPA 并携带 `?site=<code>`。
- 生产部署配置、真实 DNS/TLS、新增 Site 的运行时自动发现（dev 阶段需同步更新环境变量映射）。
- 把 UI 抽取到共享包（`packages/ui`）的重构；本次只复制最小集。
- 主题切换器与本地主题偏好脚本；仅沿用复制过来的样式规则。
- 修复根 TypeScript 配置里另外两个失效引用。
- 修改既有读者 SPA、后台 SPA 的业务代码、既有媒体 Nginx、生产编排、端口或镜像版本。
- 三条刻意保留的运维风险（媒体 URL 永久可取、改已发布 slug 导致旧链接 404、未配置媒体前缀时裂图）。
- 新增 GLOSSARY 术语或 ADR 以外的领域文档改动。

## Further Notes

- dev 验证使用 `*.example.test` 形式的 Host 头，无需真实 DNS/TLS；环境变量映射在 dev 覆盖 huatian、demo-news、demo-travel。
- dev 种子里的 `sitePublicBaseUrl` / `mediaAccessPrefix` 可能指向外部 https 域名：canonical 指向该域名、本地图片可能裂图，接受该现象，与既有运维风险一致。
- 站点停用后的缓存可见窗口与 ViewCount 偏低都是已接受的代价；生产化前若要消除，需要重新决策（逐请求状态校验、公开计数端点）。
- ADR-0014 的 SSOT 意图与本次令牌复制存在局部偏离，必须在 ADR-0016 明写；Next 的 PostCSS 依赖仅限新应用，既有 Vite 应用构建链不变。
- 关键决策来源：`docs/next-portal-plan.md` 的 10 条定稿决策；实施阶段 A–E 的验证步骤保留在该文档中。
- 交付物概览：新 Next 应用与 workspace 接线、开发用通配 Nginx 配置与编排新增项、ADR-0016、本规格对应实现。
