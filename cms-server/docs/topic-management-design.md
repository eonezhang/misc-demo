# 专题管理模块详细设计

> 状态：设计提案，尚未实施。本文以“受约束的专题页面搭建器”为基线，不引入自由坐标画布、任意 CSS/JavaScript、实时商品接口或通用低代码引擎。

## 1. 目标与范围

专题是一个属于某个 Site、拥有独立永久链接、可预览、审核和发布的页面。页面由有序 ContentBlock 组成；Article 和 MediaAsset 只是可引用的素材。

以“新手阳台种菜指南”为例，编辑可以依次放置主视觉、配土视频、图文与推广卡、入门文章和常见问题。编辑修改草稿时，访客继续看到旧线上版本；审核通过后，整页一次性切换。

### 1.1 第一版范围

- 专题列表、新建、复制、编辑、预览、提审、撤回提审、审核、打回、立即/预约发布、线上撤回、软删除。
- 独立公开详情页 `/topics/{slug}`；第一版不做专题索引页，需要时另加。
- 主视觉、富文本、媒体、文章列表、推广卡、行动按钮六类 ContentBlock。
- 一级内容块顺序编排；Section 提供单栏/双栏布局，不允许任意嵌套。
- 站点级固定主题，移动端自动适配。
- SEO 元数据、分享图、静态 HTML、sitemap 与缓存失效。
- 独立权限、独立审核队列、只增不改的操作留痕、并发冲突检测。

### 1.2 非目标

- 不做商品系统、价格/库存同步、订单、支付或购物车。
- 不做访客自定义 HTML、脚本、样式、远程 iframe 或任意第三方嵌入。
- 不做多语言多版本、A/B 测试、个性化推荐、访问统计与营销归因。
- 不做拖拽到任意坐标、自由像素定位、无限嵌套布局或可视化 CSS 编辑器。
- 不把 HomepageLayout 改造成多页系统，也不让 Topic 依赖首页配置。

## 2. 统一术语与核心规则

- **Topic**：专题的稳定身份、站点归属、slug、线上状态和负责人。不是 Tag、Column 或 Article。
- **TopicRevision**：专题某一轮编辑的完整快照，包括标题、简介、页面设置、ContentBlock、SEO 和 slug。同一时间最多一份活动 TopicRevision。
- **PublishedTopicVersion**：审核通过时从 TopicRevision 原样冻结的线上快照；后续编辑不改变它。
- **ContentBlock**：专题里的一个内容块。稳定 `key` 只用于前端定位、差异与锚点，不作为跨系统身份。
- **Section**：最多包含两个 ContentBlock 的有序布局容器；只保存 `layout: SINGLE | SPLIT` 和两个位置，不允许 Section 再嵌套 Section。
- **TopicLink**：经过校验的页面跳转，支持站内文章、站内专题、站外 http/https、页内锚点；不接受 `javascript:`、任意协议或客户端传入 HTML。
- **PromotionCard**：运营在专题内填写的标题、图片、说明、可选展示价格和跳转；展示价格只是文案，不代表实时商品价格。

必须成立：

1. Topic、TopicRevision、所有引用文章与媒体均属于同一个 Site；公开读取按 siteId + slug 查找。
2. 保存草稿允许暂时缺少图片、文章或链接；提审前执行完整发布校验。
3. 首次发布后 slug 永久固定；未发布草稿可修改，站点内未软删 slug 唯一。
4. 同一 Topic 同时最多一份活动 Revision；待审 Revision 锁定，打回后只能由负责人修改。
5. 审核人不能是 Topic 负责人或本次提交人；通过即立即发布或登记预约时间。
6. 公开页只读取 PublishedTopicVersion，不回退到活动 Revision；撤回、软删、站点停用后不出现。
7. 引用文章只取当前 PublishedVersion；文章未上线、撤回、软删或不可见时，该卡片被省略，不能泄露草稿标题、摘要或封面。
8. 所有发布字段一起冻结、一起切换，不能出现新标题搭配旧内容块。

## 3. 总体结构与依赖

```text
admin-ui                         portal-ui / portal-web
  │                                  │
  │ 管理接口                         │ 公开接口（详情）；预览接口（管理端）
  ▼                                  ▼
topic.interfaces              topic.application
  │                             ├─ TopicEditingService
  │                             ├─ TopicReviewService
  │                             ├─ TopicPublicationScheduler
  │                             ├─ TopicPreviewQuery
  │                             └─ PublicTopicQuery
  │                                  │
  └──────────────────────────────► domain + repository ports
                                     │
                        ┌────────────┴───────────┐
                        ▼                        ▼
              topic.infrastructure       Article / Media / Site
              PostgreSQL + Flyway        仅经公开应用接口或领域端口访问
```

后端新增顶层 `cn.tripcrm.cms.server.topic` 功能包，内部沿用 `domain/application/infrastructure/interfaces`。Topic 不读取 article/media 的 JPA Entity、Repository Adapter 或 Controller。

- 文章：复用 `PublishedArticleRepository.findPublishedByIds` 与 `PublicArticleSummaryAssembler` 的应用层能力；若包可见性不允许，向 article 暴露小型应用端口，而不是复制查询。
- 媒体：新增 `MediaReferencePort`，只提供“本站未软删媒体是否存在/类型是否匹配”和公开 URL 组装；不重新实现媒体上传。
- 审核：Topic 自有 TopicReviewRecord，不把 topicId 塞进 Article 的 review_record。审核队列可以复用 UI 模式，但使用独立数据和接口。
- 发布调度：复用现有 Clock、UTC Instant 与每 30 秒数据库轮询的模式；Topic 有自己的 claimDue 查询、发布事务、缓存失效和留痕。合法预约窗口沿用当前时间 +2 分钟至 +90 天，多实例使用 `FOR UPDATE SKIP LOCKED` 认领；调度批量上限与单批失败策略在实现时按现有发布器保持一致。
- 站内链接：文章选择器保存 `{kind: ARTICLE, articleId}`；公开组装时再生成 `/articles/{当前slug}`，避免复制标题和 slug。

## 4. 后端领域设计

### 4.1 Topic 聚合

```java
record Topic(
    Long id, Long siteId, PublicationState publicationState,
    Instant publishedAt, long authorId, long version,
    long createdBy, long updatedBy, Instant createdAt,
    Instant updatedAt, Instant deletedAt) {}

record TopicRevision(
    Long id, Long siteId, Long topicId, TopicContent content,
    ReviewState reviewState, Instant submittedAt, Long submittedBy,
    String submissionNote, Instant publishAt, long version,
    Instant createdAt, Instant updatedAt, long updatedBy,
    boolean active) {}

record TopicContent(
    String title, String slug, String summary,
    Long coverMediaId, TopicPresentation presentation,
    List<Section> sections, TopicSeoMetadata seo) {}
```

Topic 使用自己的 `TopicPublicationState`、`TopicReviewState` 与 `TopicSeoMetadata`，值和规则与文章相同，但不直接依赖 article 包的领域类。代码示意中的 `PublicationState`/`ReviewState` 均指这两个 Topic 类型。现有 `SeoMetadata` 绑定 ArticleErrorCode；只有未来确有第三个消费者时，才把通用值对象提炼到 common，并同时保持文章错误契约不变。Topic 与 TopicRevision 的 version 同步推进，HTTP 只暴露一个 expectedVersion。

核心方法：

- `Topic.create(siteId, actorId, now)`：初始 NOT_PUBLISHED，version=1；配一份空 DRAFT Revision。
- `Topic.revise(...)` / `beginEditingWhileLive(...)`：只改活动可编辑 Revision；线上继续冻结。后一场景在一个 `LiveEdit` 结果中同时返回推进后的 Topic 与新 Revision。
- `TopicRevision.submit(note, expectedVersion, actorId, now)`：DRAFT/REJECTED → IN_REVIEW，之后锁定。
- `withdrawSubmission(...)`：IN_REVIEW → DRAFT，不产生审核结论。
- `approve(publishAt, ...)` / `reject(reason, ...)`：只允许 IN_REVIEW；通过时生成 PublishedTopicVersion。
- `Topic.withdraw(...)`：PUBLISHED → WITHDRAWN，要求理由，保留内容。
- `Topic.softDelete(...)`：仅 NOT_PUBLISHED/WITHDRAWN 且不存在 APPROVED 活动 Revision；线上专题必须先撤回。
- `Topic.requireIndependentReviewer(revision, reviewerId)`：负责人和提交者均不能自审。
- `markPublished(...)` / `voidSchedule(...)`：预约到期、取消预约的专用状态转换。

### 4.2 ContentBlock 模型

用封闭类型表达白名单，数据库可以存 JSON，但 Java 写路径必须先转换成受检对象，不能把 Map 一路传到前台。

```text
Document = { schemaVersion: 1, presentation, sections[] }
Section  = { key, layout: SINGLE|SPLIT, slots: { primary?, secondary? } }
Block    = Hero | RichText | Media | ArticleList | Promotion | ActionGroup
```

| 类型 | 字段 | 草稿规则 | 提审规则与公开行为 |
|---|---|---|---|
| `HERO` | eyebrow、title、description、imageMediaId、imageAlt、links[]、alignment | title 可暂空 | title 必填；最多 2 个链接；图片必须为本站 IMAGE；按钮文字与合法链接成对出现 |
| `RICH_TEXT` | heading、bodyMarkdown、bodyHtml | 可空 | 服务端从 Markdown 生成并净化 HTML；不接收可信 HTML |
| `MEDIA` | heading、items[{mediaId, alt, caption, link?}]、display: SINGLE\|GRID | 可空 | 至少 1 项，最多 6 项；IMAGE/VIDEO 类型必须匹配；视频使用受控播放器 |
| `ARTICLE_LIST` | heading、description、articleIds[]、layout: LIST\|GRID | 可先建空块 | 1–20 个不同 id，全部属于本站且未软删；公开时按配置顺序批量查询当前线上卡片，缺失项跳过 |
| `PROMOTION` | heading、cards[{title, description, mediaId?, alt, displayPrice?, link?}] | 可空 | 1–6 张卡；displayPrice 当纯文本，不承诺价格时效；有媒体则 alt 必填 |
| `ACTION_GROUP` | heading、description、links[]、alignment | 可空 | 1–3 个链接；只渲染真实 `<a>` 或站内路由，不执行自定义动作 |

公共限制建议：50 个 Section、100 个 ContentBlock、每个专题引用文章总数最多 200、富文本合计最多 100000 字符。`key` 使用管理端生成的 UUID，单个文档内唯一；服务端校验格式与唯一性。`schemaVersion` 从 1 开始，新增破坏性结构时使用显式迁移或同时支持旧版读取。

展示配置只提供 `theme: SITE_DEFAULT`、Section 背景 `DEFAULT | MUTED | ACCENT_SOFT`、内容宽度 `NORMAL | WIDE`。第一版不开放色值、字号、字体、边距、定位、z-index 或响应式隐藏。

### 4.3 两阶段准备与校验

`TopicContentPreparer` 是写路径的小型入口，隐藏整个准备过程：

1. 校验文档大小、Section 结构、ContentBlock 类型、字符串长度和数组上限。
2. 所有富文本经 Markdown renderer + sanitizer；持久化 Markdown 与安全 HTML，不将请求中的 bodyHtml 当真。
3. 批量收集 mediaId、articleId 和站内目标，避免逐字段访问数据库。
4. 校验媒体属于本站、未软删且类型正确；文章属于本站且未软删。
5. 构造不可变 TopicContent。

`TopicPublishValidator` 在提审时再次执行完整校验：slug 必填、title 必填、至少一个可见 ContentBlock、HERO/链接/图片替代文本/文章数量等满足发布要求。保存草稿返回非阻塞 warnings，例如“文章尚未上线，公开页暂时不会显示”；提审不因为有未上线引用文章而失败，因为公开读取本来就会跳过。

### 4.4 发布事务

立即发布顺序：权限 → 读取 Topic + 活动 Revision + 锁/version 校验 → 自审校验 → 状态转换 → 冻结 PublishedTopicVersion → 旧当前版本标记 superseded → 保存 Topic/Revision → 追加 TopicReviewRecord → 提交事务。

撤回、预约到期、预约作废采用同样的聚合版本守卫与留痕。预约调度按 `publish_at <= now` 查询 APPROVED 活动 Revision，逐条在短事务中处理；不使用长事务包裹多个专题，不保存本地时间。

## 5. PostgreSQL 与 Flyway

新增一个后续编号迁移，例如 `V27__topic_page_builder.sql`，不修改既有迁移。表名使用 topic 前缀，避免与 PublishedVersion/ReviewRecord 混淆。

| 表 | 关键列 | 约束与索引 |
|---|---|---|
| `topic` | id、site_id、slug、publication_state、published_at、author_id、version、created/updated/deleted 审计列 | FK site/author；未软删 `(site_id, slug)` 唯一且草稿可暂空；`(site_id, updated_at desc, id desc)`；发布状态索引 |
| `topic_revision` | id、site_id、topic_id、content_json、review_state、submitted/publish_at、version、active、审计列 | FK topic/site；`(topic_id) where active` 唯一；`(site_id, review_state)`；`(publish_at) where review_state='APPROVED' and publish_at is not null` |
| `published_topic_version` | id、site_id、topic_id、revision_id、content_json、published_at、superseded_at | FK topic/revision；`(topic_id) where superseded_at is null` 唯一；公开查询 JOIN Topic 的 `(site_id, slug)` |
| `topic_media_reference` | site_id、owner_type、owner_id、media_id | FK site/media；`(owner_type, owner_id, media_id)` 唯一；`(site_id, media_id)` 删除保护索引；不直接 FK Revision/PublishedVersion，避免软删 Topic 后阻止媒体行软删 |
| `topic_review_record` | id、site_id、topic_id、revision_id、revision_version、actor_id、conclusion、reason、publication_type、created_at | 只 insert/read；FK；`(site_id, created_at desc)` 和 `(topic_id, created_at)` |

`content_json` 使用 PostgreSQL `jsonb`，包含 title、slug、summary、coverMediaId、presentation、sections、SEO 和净化后的富文本。公开快照不能只存 topic_revision_id：否则后来修改 Revision 会改变线上页面。文章 id、媒体 id 保留在 JSON 内；不为每个 Block 建独立内容表。

slug 的权威值只存在于 Topic，Revision 与 PublishedTopicVersion 的 content_json 各保留当时的快照副本供审核和差异查看；唯一索引建在 `topic(site_id, slug) where deleted_at is null and slug is not null`，而不是历史 Revision 表，否则同一专题的下一份 Revision 会与自己冲突。保存时在一个聚合操作中同步权威值与 Revision 快照，公开读取使用 Topic 的权威 slug。

媒体引用在保存 Revision 和冻结 PublishedTopicVersion 时同步写入 `topic_media_reference`；owner_type 区分 REVISION/PUBLISHED_VERSION，owner_id 只在该 Topic 未软删时视为有效。媒体删除的原子 `update ... where not exists` 除现有文章判定外，再 JOIN topic 并排除 `topic.deleted_at is not null` 的引用。草稿、待审、已撤回及历史线上版本都继续阻止删除；Topic 软删后解除阻止。媒体表自身仍需软删，不能用外键物理阻止 `deleted_at` 更新。`topic_media_reference.media_id` 的外键只阻止物理删除媒体，不影响软删；owner_id 不设指向 Revision 的 FK，Topic 软删后即可在查询中忽略引用。禁止物理删除仍被引用的媒体、Revision 或 PublishedTopicVersion，沿用现有软删与历史保留规则。

为保证并发，引用写入与媒体删除都在同一数据库事务里锁定同一 `media_asset` 行，再检查 `deleted_at`、写引用或复查 `not exists`；删除和引用表变更提交后才返回成功。不能只做应用层“先查一下再删”，否则并发保存可能把引用写到刚删除的媒体上。

公开详情查询必须 JOIN `topic` 并检查 `publication_state='PUBLISHED' AND deleted_at IS NULL`，不能仅靠 published_topic_version 有当前行。列表分页、当前线上快照和历史快照保留策略与文章一致；第一版只保留一份被替换快照，不做完整历史回滚。

## 6. HTTP 接口设计

所有管理路径以 `/api/admin/sites/{siteCode}` 为前缀，沿用 Cookie Session、CSRF、Bean Validation、MapStruct 与 ProblemDetail。公开路径以 `/api/public/sites/{siteCode}` 为前缀。

### 6.1 管理端

| 方法与路径 | 用途 | 权限 |
|---|---|---|
| `GET /topics?query=&publicationState=&reviewState=&page=&size=` | 分页列表，线上状态与审核状态分开筛选 | `topic:readAny`，或负责人读自己的最小列表策略 |
| `POST /topics` | 创建专题和首份草稿 | `topic:create` |
| `GET /topics/{topicId}` | 返回 Topic、活动 Revision、当前线上摘要、version、warnings | 本站成员读；敏感动作由权限控制 |
| `PUT /topics/{topicId}` | 整份保存活动 Revision | `topic:update` + 负责人规则 |
| `DELETE /topics/{topicId}` | 软删除 | `topic:delete` |
| `POST /topics/{topicId}/duplicate` | 复制当前活动/线上内容为一份新草稿，slug 置空 | `topic:create` |
| `POST /topics/{topicId}/submission` | 提审，body 含 expectedVersion/note | `topic:submit` |
| `DELETE /topics/{topicId}/submission` | 撤回提审 | `topic:withdrawSubmission` |
| `POST /topics/{topicId}/review` | `{decision: APPROVE\|REJECT, publishAt?, reason?, expectedVersion}` | `topic:approve` 或 `topic:reject` |
| `POST /topics/{topicId}/withdrawal` | 线上撤回，必填 reason | `topic:withdraw` |
| `DELETE /topics/{topicId}/schedule` | 作废预约，Revision 回 DRAFT | `topic:cancelScheduledPublication` |
| `GET /topic-reviews?...` | 专题待审队列，不混入文章 | `topic:approve` 或 `topic:reject` |
| `GET /topics/{topicId}/records` | 只读留痕 | `topic:readHistory` |
| `POST /topics/{topicId}/preview` | 从请求中的未保存草稿生成公开形态预览 | `topic:update` + 负责人规则 |
| `GET /topics/{topicId}/preview?source=ACTIVE_REVISION` | 读取已保存的活动 Revision 预览，供审核使用 | `topic:readAny` |
| `GET /topics/{topicId}/diff` | 当前线上与活动 Revision 的结构化差异 | `topic:readAny` |

更新示例：

```json
{
  "expectedVersion": 7,
  "title": "新手阳台种菜指南",
  "slug": "balcony-gardening",
  "summary": "从配土到收获的新手专题",
  "coverMediaId": 32,
  "presentation": { "theme": "SITE_DEFAULT" },
  "sections": [
    {
      "key": "8b1ebf18-...",
      "layout": "SINGLE",
      "primary": {
        "key": "8b1ebf18-block-1",
        "type": "HERO",
        "title": "新手阳台种菜指南",
        "description": "从第一盆土开始",
        "imageMediaId": 32,
        "imageAlt": "阳台上的花盆与幼苗",
        "links": []
      }
    }
  ],
  "seo": { "title": null, "description": null, "keywords": [], "shareImageMediaId": null }
}
```

响应返回完整最新 Revision、`version` 和 warnings；409 包含当前 version/updatedBy，不自动覆盖。列表项同时显示 publicationState 与 activeReviewState，例如“已上线 + 草稿修改中”。

### 6.2 公开与预览

`GET /api/public/sites/{siteCode}/topics/{slug}` 返回：

```json
{
  "id": 12,
  "slug": "balcony-gardening",
  "title": "新手阳台种菜指南",
  "summary": "从配土到收获的新手专题",
  "coverMediaUrl": "https://.../cover.jpg",
  "publishedAt": "2026-12-07T08:00:00Z",
  "presentation": { "theme": "SITE_DEFAULT" },
  "sections": [],
  "seo": {
    "effectiveTitle": "新手阳台种菜指南",
    "effectiveDescription": "从配土到收获的新手专题",
    "keywords": [],
    "shareImageUrl": null
  }
}
```

另提供 `GET /api/public/sites/{siteCode}/topics?page=0&size=100`，只返回当前已上线且未软删专题的 slug、title、summary、coverMediaUrl、publishedAt，供 sitemap 分页及未来专题索引复用；不返回活动 Revision 或审核字段。

公开响应使用独立的 RenderedBlock 视图：富文本只有安全 HTML，媒体已经组装 URL，文章只含公开摘要，站内链接已经解析。不要原样返回草稿 JSON、authorId、提交说明、reviewState、publishAt 或软删字段。

预览不是公开接口，也不需要 Redis 或临时 token。`POST /topics/{topicId}/preview` 接收当前未保存文档，经与正式保存相同的校验、净化和公开视图组装后直接返回预览 JSON；`GET .../preview?source=ACTIVE_REVISION` 返回已保存活动 Revision，供审核人使用。二者都要求 Staff Session 和相应本站权限，不写 TopicRevision、不进入 sitemap、不增加 ViewCount；响应 `Cache-Control: no-store` 和 `X-Robots-Tag: noindex, nofollow`。管理端在当前页面的全屏预览层或内部预览路由展示结果，不把未保存文档放进 URL/localStorage，也不带预览参数访问 portal-ui/portal-web。预览显示引用文章的当前公开卡片，并标记“引用内容以实时公开状态为准”。

## 7. 权限、安全与异常

新增权限：`topic:create`、`topic:update`、`topic:submit`、`topic:withdrawSubmission`、`topic:approve`、`topic:reject`、`topic:withdraw`、`topic:cancelScheduledPublication`、`topic:delete`、`topic:readAny`、`topic:readHistory`。

内置角色建议：EDITOR 获得 create/update/submit/withdrawSubmission/readAny/readHistory；AUDITOR 获得 readAny/approve/reject/withdraw/cancelScheduledPublication/readHistory；ADMIN 获得 readAny/delete/withdraw，并通过自定义 Role 可组合其他权限。不能通过判断 Role 名代替 Permission；管理端按钮权限只是提示，后端每次都必须重新鉴权。

安全规则：

- 所有读取与写入先经 SiteContextAuthorizer，再以 siteId 查询，跨站 id 返回 404，不能仅依赖前端当前站点。
- 富文本只信任服务端 sanitizer；普通文案按纯文本渲染，URL 走白名单校验，外链按产品策略增加 `rel="noopener noreferrer"`。
- JSON 请求、字符串长度、数组长度、媒体类型、跳转目标均在服务端限制；预览接口按普通管理请求记录元数据，不记录正文。
- `TopicErrorCode` 至少覆盖：NOT_FOUND、VERSION_CONFLICT、SLUG_CONFLICT、SLUG_IMMUTABLE、NOT_EDITABLE、REVIEW_STATE_CONFLICT、PUBLICATION_STATE_CONFLICT、SELF_REVIEW_FORBIDDEN、INVALID_DOCUMENT、INVALID_BLOCK、INVALID_LINK、MEDIA_NOT_FOUND、ARTICLE_NOT_FOUND、DELETE_REQUIRES_WITHDRAWAL、SCHEDULE_CONFLICT。

## 8. 管理端完整设计

### 8.1 页面与导航

在后台“内容管理”下新增“专题管理”，另设“专题审核”入口，避免编辑把审核操作混在自己的工作区。

- `/topics`：列表；`/topics/new`：新建；`/topics/:id/edit`：搭建器。
- `/topic-reviews`：待审列表与审核详情。
- 导航和路由懒加载；切换 Site 后清空当前编辑文档，以 `currentData` 防止显示上一站内容。

列表列为：标题/slug、线上状态、编辑状态、负责人、更新时间、预约时间、操作。筛选：关键词、线上状态、审核状态；空状态提供“新建专题”。复制和删除放入行操作；已上线专题不能直接删除。

### 8.2 搭建器布局

桌面三栏，而不是自由画布：

```text
顶部：返回 | 专题标题/状态 | 保存草稿 | 预览 | 提审
左侧：页面大纲（Section 与 Block，增删、复制、上移/下移）
中间：页面预览（桌面/平板/手机宽度，点击选中 Block）
右侧：选中 Block 的字段表单；无选中时显示页面设置与 SEO
```

第一版排序提供上移/下移按钮，拖拽只是增强，不是唯一操作。点击大纲或画布均选中同一块；右侧表单显示该块类型和固定字段。Section 的 SPLIT 只提供左右两个槽位，移动端自动纵向排列。

页面设置包括标题、slug、简介、封面、SEO、分享图。文章选择器支持关键词搜索、已发布状态提示、批量添加和人工排序；媒体选择器复用 `features/pick-media`。推广卡提供明确的“展示价格（文本，不实时同步）”帮助文案。

### 8.3 编辑状态与保存

新增 `entities/topic` 管理 API 类型与 RTK Query endpoints；`pages/topic-editor` 管理编辑工作区。`TopicEditorPage` 负责请求、保存、提审、预览和错误处理，`TopicEditorView` 只接收 props。

编辑本地状态保留：服务端 seed、expectedVersion、document、dirty、saving、selectedBlockKey、validationErrors/warnings。ContentBlock 使用稳定 key，禁止用数组 index 作为 React key。更新必须不可变，RTK Query 缓存数据不得直接修改。

编辑器中部复用同一套展示组件和主题样式，但不复用 portal-ui 的 store、路由或数据请求。输入中的正文可以先显示纯文本/受控 Markdown 预览；点击“预览”后以服务端净化和组装结果为准，避免本地与线上 XSS 规则不一致。

保存策略：显式“保存草稿”为主；停止输入 2 秒后防抖自动保存，页面卸载/切换站点前若仍有 dirty 或保存中则提示。同一编辑页同时只允许一个保存请求，失败可重试；提审、撤回、预览和离开前必须等待在途保存完成并处理失败，不能让旧保存响应覆盖新状态。自动保存不自动提审，不覆盖 409。发生版本冲突时显示“他人已更新”，提供查看新版本和复制本地草稿；不自动合并。

提审前在前端定位必填字段，但最终由后端裁定；待审时字段只读，可“撤回提审”；打回后显示理由并允许负责人继续编辑。已上线页面显示“当前公开版本”和“正在编辑的新版本”，提供两个独立预览入口。

### 8.4 审核体验

审核详情展示：专题元数据、桌面/移动预览、提交说明、与当前线上版本的差异、引用内容警告、发布方式（立即/预约）、通过和打回。

差异先按“页面信息/SEO/ Section 顺序/Block 内容与引用”结构化展示；富文本可提供文本差异，不要求对 JSON 原文做逐字符比较。审核人本人是负责人或提交人时禁用裁决并解释。通过后显示线上地址；预约通过显示 UTC 对应的站点本地时间，但提交 Instant。

## 9. 读者前台与静态 SEO 前台

### 9.1 共用渲染契约

两端按同一份 PublicTopicView 渲染，但不共享 Redux 或编辑器状态。新增 `TopicRenderer`，内部按 section → slot → block 映射到白名单 React 组件；遇到未知 block 类型时跳过该块并记录开发警告，不让整页崩溃。

- HERO 使用语义标题、图片 alt、真实链接；不根据运营文本生成 HTML。
- RICH_TEXT 渲染已净化的正文；链接、图片、视频都保留键盘与移动端行为。
- ARTICLE_LIST 复用 ArticleCard 的展示语义；返回空列表时省略整个块，不显示“暂无文章”破坏落地页。
- MEDIA 图片懒加载并提供尺寸/宽高比，首屏 HERO 图片优先加载；视频不自动带声播放。
- PROMOTION 使用普通链接卡片，不显示库存、销量、倒计时等虚构事实。
- ACTION_GROUP 支持页内锚点和合法链接，不嵌入自定义脚本。

公开路径为 `/topics/{slug}`；未发布、撤回、软删、跨站或未知 slug 均 404。预览只在管理端内部路由呈现，不通过给公开 URL 加 `?preview=true` 实现。Next 收到公开 API 404 时调用 `notFound()`，缓存 404；其他 API 失败继续进入错误页，不能把后端故障伪装成专题不存在。

### 9.2 portal-ui（Vite SPA）

新增 `entities/topic/api/topicApi.ts`、公开类型和 `/topics/:slug` 路由。页面使用现有 currentSite、baseApi、错误边界、LoadingState；API 数据驱动 `TopicRenderer`。slug/site 改变时重新请求，响应未到时不能保留旧专题内容。

### 9.3 portal-web（Next.js）

新增 `app/[siteCode]/topics/[slug]/page.tsx` 和对应展示组件，服务端调用 `getTopic(siteCode, slug)`。`generateMetadata` 生成 title、description、keywords、canonical、Open Graph 分享图；无 sitePublicBaseUrl 时省略 canonical/og:url，与现有约定一致。与现有文章详情一致，不为每个 slug 调用 `generateStaticParams`；构建只生成已知 Site，专题路径按 ISR 请求时生成并缓存。"静态 HTML" 指服务端渲染结果，不要求构建时穷举未来创建的所有专题。

专题使用 `WebPage` JSON-LD；包含问答的 RICH_TEXT 不自动声称 FAQPage，除非未来把 FAQ 建成独立结构化 Block。BreadcrumbList 为“首页 → 专题标题”。正文、链接、图片与公开文章卡片进入首屏 HTML，不能仅靠 hydration 后出现。

将已发布专题加入 sitemap，缓存标签为 `site:{siteCode}` 与 `topic:{siteCode}:{slug}`，初始 `revalidate=300`，sitemap 保持 600。第一版沿用现有 ISR 可见窗口；发布/撤回/文章变更后的主动 revalidate 需要后端到 Next 的可信回调与密钥，不应由公开 GET 接口顺带调用。若没有该回调，文档与验收必须承认最长约 5 分钟的延迟。

## 10. 缓存、性能与降级

后端公开 Topic 按 `(siteId, slug)` 缓存冻结文档，按 `site:{id}:topic:{slug}` 失效；专题发布、撤回、软删和 slug 首次固定时失效。文章当前卡片不嵌入不可变的 Topic JSON，而在公开组装时批量读取当前 PublishedVersion。

组装流程：读取 PublishedTopicVersion → 收集所有 articleId/mediaId/link articleId → 每类一次或分批查询 → 生成公开视图。避免每个 Block 一次 SQL。当前第一版以顺序批量查询为默认，不为少数内容块复制首页的并行复杂度；若后续测量确有需要，再用 `BoundedFanOut`、8 个数据库许可和明确截止时间做块级隔离，且事务外执行。

HERO、富文本等专题自身内容由冻结文档完整返回；引用文章缺失只省略对应卡片。数据库异常不能悄悄把专题渲染成空白 200：冻结文档缺失或读取失败返回正常错误；只有合法不可见引用被过滤。后台提示与公开过滤分开，避免用“降级”掩盖系统故障。

## 11. 测试与验收

### 11.1 后端

以真实 Spring + PostgreSQL/Redis Testcontainers 的 HTTP 接缝测试为主：

- 创建只有标题的草稿；缺 slug 可保存、不能提审；保存后重载内容一致。
- 每种 Block 的合法/非法输入、跨站文章/媒体、非法链接、富文本 XSS、文档上限。
- 草稿编辑不改变公开旧版；提审锁定；撤回提审；打回理由；自审禁止。
- 立即发布、预约发布、取消预约、撤回、删除守卫、slug 唯一与首次发布后固定。
- 两人保存/审核冲突返回 409，不覆盖。
- 公开接口只返回当前线上版本；引用文章撤回后卡片消失、其他卡顺序不变。
- 公开响应不含审核和编辑字段；预览需登录、不写正式 Revision，响应禁止缓存。
- 媒体被 Topic 草稿或线上版本引用时不可删除。
- 站点隔离、角色权限、CSRF 和 ProblemDetail 错误结构。

### 11.2 前端

- 管理端：Block 增删/复制/移动、稳定 key、不可变更新、字段错误定位、未保存提醒、自动保存、409、站点切换清理、权限按钮与只读状态。
- 预览：未保存草稿可预览，移动端预览与字段选择一致；无权限请求有明确错误页；预览不写正式 Revision。
- 读者端：所有 Block 类型、未知类型跳过、空文章块省略、非法内容不执行、404 与加载状态。
- portal-web：metadata、canonical 缺失回退、sitemap、WebPage/Breadcrumb JSON-LD、缓存标签、静态 HTML 含专题正文。
- 无障碍：键盘完成编排与审核，焦点归还，图片 alt，触控目标与减少动态效果。

### 11.3 核心端到端验收

编辑创建专题，加入 HERO、视频、双栏图文与推广卡、文章列表；保存未发布草稿并手机预览；另一账号审核并立即发布；访客和静态 SEO 页面看到同一版本。编辑再修改标题，公开页仍是旧标题；通过后变新标题。撤回其中一篇文章，专题不泄露它；撤回整个专题后公开页 404。另一站点用相同 id/slug 无法读取。

## 12. 实施顺序

1. **领域与数据底座**：迁移、Topic/TopicRevision/PublishedTopicVersion、ContentBlock 校验、权限、基础 CRUD。
2. **完整发布闭环**：提审/审核/预约/撤回/留痕/冲突、公开详情、文章与媒体批量组装。
3. **管理端最小可用**：列表、搭建器、文章/媒体选择器、保存、预览、审核页。
4. **读者端**：portal-ui 路由与 TopicRenderer，响应式和无障碍。
5. **SEO 与运维**：portal-web、metadata、sitemap、缓存失效策略、媒体引用保护、审计与指标。
6. **后续迭代**：自动文章流、FAQ 独立块、模板库、主动 ISR revalidate、可信商品数据源。每项独立评审，不在初版隐式加入。

## 13. 实施前仍需确认的产品决策

本设计已经按推荐值收敛，但以下会影响权限、公开行为或兼容性，编码前应明确确认：

1. Topic 是否严格沿用文章的“审核通过即发布、不能自审、负责人才能改草稿”规则。
2. 第一版内容块、数量和布局上限是否按本文执行；是否需要 FAQ 独立块。
3. 推广卡是否确定不接商品系统，展示价格只作为人工维护文案。
4. 专题预览是否允许未登录用户凭链接查看；本文默认不允许。
5. 发布/撤回是否接受现有 Next ISR 最长约 5 分钟的公开缓存窗口。
6. 是否接受第一版只保留一份线上历史快照、不支持完整回滚。
