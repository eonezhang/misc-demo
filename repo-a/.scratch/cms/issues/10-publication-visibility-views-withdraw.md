# 10: 上线与站点前台读取 — 遮蔽、阅读量、撤回与软删

**What to build:** 认可即将活动 `Revision` 的完整内容冻结为 `PublishedVersion`。首次发布时文章进入线上可见；已发布文章更新时，当前线上版本继续可见，直到新 Revision 立即或预约生效后原子替换。`AccessPolicy` 为 SUBSCRIBED 的文章由后端遮蔽正文。撤回保留未发布修改但清除其审核资格。

**Blocked by:** 09 审核流程 — 提审、队列、认可与打回

**Status:** ready-for-agent

- [x] 认可且预约为空时内容立即线上可见；`PublishedVersion` 与来源 Revision 的 Markdown、HTML 完全一致
- [x] 公开详情接口按 slug 读取，路径含站点段；未上线、被打回、待审、已撤回的文章对前台一律 404
- [x] 免费文章返回正文（HTML 与 Markdown 两种形态）；正文里的 `media://` 占位在输出时被替换成"站点配置的媒体访问前缀 + 相对地址"
- [x] 站点未配置媒体访问前缀时，占位保持原样输出且记录一条告警日志，不裁掉内容、不返回错误
- [x] SUBSCRIBED 文章对匿名访客的响应中**不含正文任何形态**，只给标题、摘要、标签、栏目、发布时间、可见性策略与阅读数；`SubscriptionPolicy` 本期由恒返回"无权利"的适配器实现
- [x] `Preview` 恒等于 `Summary`：不存在按比例截断或"更多"分隔符的实现痕迹
- [x] 成功返回正文时 `ViewCount` 原子 +1；被遮蔽成摘要的访问、后台送审详情的读取均不计数；计数不经缓存
- [x] 再编辑已上线文章产生新的活动 Revision，`PublicationState` 保持已上线，前台在再次过审前读到的是旧 PublishedVersion；更新的标题、摘要、正文和其他属性一起切换
- [x] 撤回需 `article:withdraw` 且必须写理由；撤回后 `PublicationState` 为已撤回，前台该 slug 立即 404，`ReviewRecord` 留有撤回理由；活动 Revision 内容保留并回到 DRAFT、清除预约和审核资格
- [x] 已撤回内容重新上线必须再次走提审与认可，不能复用"曾经通过"
- [x] 尚在线上或已通过状态的文章禁止直接删除，提示必须先撤回；撤回后删除为软删终态，前台与所有默认列表都不再出现
- [x] 换栏目不改变已上线文章的链接（详情按 slug 定位，不含栏目）
- [x] 停用栏目后其下已上线文章仍可正常读取（导航里消失，文章页不 404）
- [x] 有上线文章的栏目禁止删除、只能停用
- [x] 站点被停用后其全部公开接口 404，包括此前可正常读取的文章


## Comments

实现落点（`./gradlew test` 全套件 194 条测试全绿，含本工单新增 10 条，需 docker 在跑）：

- **表**（`V11__publication_visibility_and_view_count.sql`）：`article` 增加 `published_at`（只在认可时推进）与 `view_count`（默认 0，纯计数不参与乐观锁）；新增 `published_version`，它逐字保存被认可 Revision 的 Markdown、HTML、标题、摘要、封面、访问策略与 SEO，`revision_id` 指向来源。`superseded_at` 为空的那一行是当前生效版本，唯一索引 `uq_published_version_current` 保证每篇至多一份；新版本上线时旧行降为历史，更旧的快照在同一次发布里清掉（只留一份历史）。`review_record.conclusion` 放开到 `APPROVE / REJECT / WITHDRAW`。
- **领域**：`Article.publish` 把线上事实推进为 PUBLISHED 并记录发布时间（编辑已上线文章不会改变它）；`Article.withdraw` 只允许从 PUBLISHED 出发；`Article.requireSoftDeletable` 硬拒"仍在线或这份内容已通过"的删除；`Article.beginEditing` 在"已上线 + 已通过"时把内容解锁回 DRAFT 再改写，因此线上那份冻结副本不受编辑影响。`Revision.reopenAfterWithdrawal` 让撤回后的内容回到草稿并清空上一次提交，重新上线必须再次提审 + 认可。`PublishedVersion.freeze` 是唯一的生产入口。
- **认可即上线**：`ArticleReviewService` 在同一事务里推进文章线上状态、Revision 审核状态并写入 `PublishedVersion`；打回只动审核阶段。预约发布（`publishAt`）留待工单 11，本工单的认可一律立即上线。
- **已发布文章更新**：已发布文章编辑时，`Article` 的 `PublicationState` 保持 `PUBLISHED`，新内容只在活动 Revision 中；公开读取继续依赖旧 PublishedVersion，直到审核立即生效或预约到期。新内容生效时完整替换标题、摘要、正文、栏目、标签、封面、访问策略和 SEO 字段。
- **遮蔽与计数**：`SubscriptionPolicy` 是 domain 端口，实现恒返回"无权利"；SUBSCRIBED 内容只输出标题、摘要、标签、栏目、发布时间、可见性策略、阅读数、封面与 SEO，`bodyHtml` / `bodyMarkdown` 两个键在响应里根本不存在（`@JsonInclude(NON_NULL)`）。`preview` 恒等于 `summary`。只有成功返回正文时走 `update article set view_count = view_count + 1` 的数据库原子自增并回读，被遮蔽的访问与后台送审详情都不计数、也不经缓存。
- **媒体地址**：读路径把 `media://<id>` 换成"站点配置 `mediaAccessPrefix` + 库内相对地址"，HTML 与 Markdown 两种形态都替换；未知媒体保留占位。站点未配置前缀时整篇只记一条 WARN、占位原样输出、正文不裁、不返回错误——测试用 Logback appender 断言恰好一条 WARN。
- **撤回与软删**：`POST /articles/{id}/withdrawal` 需 `article:withdraw` 且理由必填，写一条 `WITHDRAW` 留痕并保留理由；`DELETE /articles/{id}` 需 `article:delete`，在线或已通过时 409 `ARTICLE_DELETE_REQUIRES_WITHDRAWAL`，撤回后可软删，slug 立即释放供复用。删除用刚读到的版本做条件更新，并发编辑仍会 409。
- **栏目删除**：`ColumnAdministration.delete` 先查 `hasArticles`，DELETE 语句里同时 `not exists` 子栏目与文章；有文章的栏目 409 `COLUMN_HAS_ARTICLES`，只能停用。软删文章仍持有栏目外键，因此按"任何文章"判定而不是只看已上线，避免外键错误漏成 500。
- **不在本工单**：预约发布与轮询（11）、公开列表/标签聚合页/配置缓存（12）、媒体引用即禁删（14）。

## 评审轮修复

- **非法撤回没有回归测试**：删除 `Article.withdraw` 的 `PUBLISHED` 守卫后整套 `PublicationApiTest` 仍然全绿（变异实验证实）。补 `withdrawingContentThatIsNotPublishedIsRejectedWithoutAnyRecord`：草稿与待审内容撤回都 409 `ARTICLE_PUBLICATION_STATE_CONFLICT`、不写留痕、不推进版本；另在既有撤回用例里补"已撤回不能再次撤回"。重跑同一变异后该变异被 2 条测试杀死。
- **`mediaAccessPrefix` 可从 HTML 属性逃逸**：`SiteConfigKey.validateHttpsUrl` 原先只校验 `https://` + 结尾无斜杠 + 长度，值里的引号/尖括号会被 `PublicMediaUrls` 原样拼进已净化 HTML 的 `src`。改为在配置写入边界拒绝 `" ' < > \`` 与空白/控制字符，新增机器可读码 `URL_CONTAINS_UNSAFE_CHARACTER`；合法查询串（`& ? = %`）不受影响。`SiteConfigItemTest` 与 `SiteConfigApiTest` 各补一条，后者同时断言被拒值不入库。
- **暂不处理（评审建议）**：`recordView` 改用 `UPDATE … RETURNING`、前缀只解析一次并批量取媒体 id、`ArticleReviewService` 拆成显式 `approve/reject` 入口、`Article.stored` 的位置参数收成 record——均为优化/重构，不改变本工单行为，留到对应工单或单独改动。
