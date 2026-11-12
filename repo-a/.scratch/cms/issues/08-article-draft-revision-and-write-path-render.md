# 08: 文章草稿与两份状态 + 写路径渲染

**What to build:** EDITOR 建立一篇 `Article`（只填标题也能存下），在自己的 `Revision` 里写 `Summary`、`Body`、`CoverImage`、SEO 字段、`AccessPolicy`，挂 `Column` 与 `Tag`，引用 `MediaAsset`。保存时完成 Markdown→HTML 渲染与净化并把两者一起入库（ADR-0003），HTML 中的媒体保持 `media://` 占位。`Article` 的 `PublicationState` 与 `Revision` 的 `ReviewState` 从此是两个彼此独立的字段。审核动作在工单 09，上线在工单 10。

**Blocked by:** 03 站点配置十二个键与变更留痕, 05 栏目树与公开导航, 06 标签词表与归一化, 07 媒体上传与缩略图

**Status:** ready-for-agent

- [x] 新建文章只需标题即可存为草稿；`PublicationState` 为未上线，`ReviewState` 为草稿
- [x] EDITOR 只能修改自己创建的草稿；改他人草稿被拒（他可经由 `article:readAny` 看到标题但不能改）
- [x] 每篇文章同时最多一份 Revision：不存在两份并行编辑中的内容
- [x] 更新携带 `expectedVersion`，被他人改过时返回 409 且响应含对方版本号与最后修改人；无自动合并
- [x] slug 由人工填写，4–80 字符且必须匹配“小写字母数字与连字符”的规则，站点内唯一；首次发布后不可修改，DELETED 文章释放的 slug 可复用
- [x] 标题 ≤200、正文 Markdown ≤100000、摘要长度上限读自站点配置（默认 500），Summary 为纯文本
- [x] 正文保存时渲染并净化，Markdown 与 HTML 两个字段同时入库；净化产物允许 video/audio/source/img，剥离 script/style/on* 事件属性，禁 iframe
- [x] 图片语法 `![alt](media://<id>)` 与音视频指令块渲染后仍在 HTML 里保持 `media://` 占位形式，不含任何绝对地址
- [x] 挂标签时归一化复用生效；标签数量超过本站配置上限时报错并说明上限，绝不静默截断；允许 0 个标签
- [x] `AccessPolicy` 默认 FREE，可置 SUBSCRIBED；`CoverImage` 可空
- [x] SEO 四项可填且有长度上限（标题 ≤70、描述 ≤170、关键词最多 10 个且每个 ≤30），留空时兜底规则生效（标题拼站名、描述取摘要截断），兜底模板不作为可配字符串暴露
- [x] 草稿保存时若正文引用了不存在或已停用的媒体，保存成功但响应带警告，不拒绝
- [x] 同一文章重复引用同一媒体被允许

## Comments

实现落点（`./gradlew test` 全套件全绿 + `./gradlew mediaHeapUploadTest` 全绿，需 docker 在跑）：

- **表**（`V9__create_article.sql`）：`article` 存身份、slug、栏目、作者、`publication_state` 与版本；`article_revision` 存标题/摘要/正文 Markdown+HTML/封面/AccessPolicy/SEO/`review_state`，`uq_article_revision_article` 保证一篇文章同时最多一份 Revision。slug 用部分唯一索引 `uq_article_slug_active`（`deleted_at is null`）让软删文章释放 slug；工单 06 的 `article_tag` 在此补上 `article_id` 外键。
- **两份状态**：`Article` 持有 `PublicationState`（本工单恒为 NOT_PUBLISHED），`Revision` 持有 `ReviewState`（本工单恒为 DRAFT）；编辑只推进版本，不碰线上状态。标题放在 Revision（内容可改），slug/栏目/标签放在 Article（身份与信息架构）。
- **只填标题**：创建请求只需 `title`，`slug` 允许暂缺（草稿）；更新时省略 slug 表示保留现有永久链接，空串才表示清除。这是"标题即可存草稿"与"slug 人工填写"两条验收的取舍，已写进 DTO 注释。
- **写路径渲染**（`infrastructure/render`）：自研 CommonMark 子集渲染器 + 白名单净化器，不新增第三方依赖；用户文本在生成 HTML 时转义，原始 HTML 逐标签重建，`script/style/iframe` 连同内容丢弃，`on*`/`style` 从不保留，URL 拒绝 `javascript/data/vbscript`。`![alt](media://id)` 与 `:::video{id}::: / :::audio{id}:::` 始终写成 `media://` 占位，绝不写绝对地址。
- **媒体警告**：从最终 HTML 的 `src/poster` 属性提取媒体 id（正文里提到 `media://` 字样不算引用），保存草稿时只对本站不存在/别站点的 id 给 `warnings: [{code: MEDIA_NOT_FOUND, mediaId}]`，保存照常成功；同一媒体重复引用天然去重且不报错。封面与 SEO 分享图是结构性引用（有外键），指向不存在媒体时返回 400 而不是留悬空引用。媒体本期没有"停用"状态（删除保护在工单 14），因此只能观察"存在与否"。
- **标签**：复用 `TagAdministration.resolveForAttachment`（归一化 + 复用/新建 + 停用拒绝），上限读站点配置 `maxTagsPerArticle`，超过即 400 `ARTICLE_TAG_LIMIT_EXCEEDED` 并在 `detail` 里写明上限；不截断。0 个标签与清空标签都允许。
- **SEO**：标题 ≤70、描述 ≤170、关键词 ≤10 个且每个 ≤30；关键词按提交顺序保留、不静默去重。有效值在响应里以 `effectiveTitle` / `effectiveDescription` 给出：标题留空拼"标题 | 站名"，描述留空取摘要截断 160 字符；模板是代码常量，不读配置。
- **并发**：更新携带 `expectedVersion`，文章行做条件更新，落后时 409 `ARTICLE_VERSION_CONFLICT` 并带 `currentVersion` 与 `lastModifiedBy`（用户名）；不做自动合并。
- **不在本工单**：`--rerender-all` 全库重渲染按工单 15 的范围实现（其验收项明确要求该启动参数），本工单只保证写路径的渲染与双字段入库。
