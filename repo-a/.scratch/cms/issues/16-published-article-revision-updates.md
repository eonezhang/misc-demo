# 16: 已发布文章无感更新与版本差异

**What to build:** 扩展现有文章模型，支持已发布文章在不撤下线上内容的情况下编辑下一版。当前 PublishedVersion 继续对 Visitor 可见；更新内容及栏目、标签、访问策略、封面和 SEO 字段都进入单独 Revision，审核通过后立即或预约替换线上版本。为审核人和有权编辑者提供当前线上内容与活动 Revision 的结构化差异。

**Blocked by:** 08 文章草稿与两份状态 + 写路径渲染, 09 审核流程, 10 上线与站点前台读取, 11 预约发布

**Status:** ready-for-agent

- [ ] 一篇文章允许保留多份历史 Revision，但同一时间最多一份活动 Revision；DRAFT/REJECTED 可继续编辑，IN_REVIEW/APPROVED 锁定；已通过和完成的 Revision 不可修改
- [ ] 编辑已发布文章时从当前 PublishedVersion 复制创建活动 Revision；已有 DRAFT/REJECTED 活动 Revision 则继续编辑；未发布文章沿用当前草稿流程
- [ ] 文章内容属性（标题、摘要、正文、封面、栏目、标签、访问策略、SEO）统一由 Revision 快照承载，审核通过前公开接口和公开列表始终返回旧 PublishedVersion
- [ ] 首次发布后修改 slug 返回 409 `PUBLISHED_ARTICLE_SLUG_IMMUTABLE`；领域与 HTTP 边界均拒绝
- [ ] 认可立即生效时，同一事务内替换完整 PublishedVersion；保留一份历史 PublishedVersion，已生效 Revision 成为不可变历史并清除活动 Revision 引用
- [ ] 已发布文章更新预约生效前保持旧 PublishedVersion；到期轮询只替换一次；站点停用时到期预约作废并留痕；若并发竞态导致轮询仍读到已撤回或已软删文章的残留预约，则作废并留痕
- [ ] `POST /articles/{articleId}/scheduled-publication/cancellation` 要求 `article:cancelScheduledPublication`；默认仅 AUDITOR 拥有。作废单独的已通过待生效预约后保留 Revision 内容，清除预约与提交资格，回到 DRAFT；当前线上版本不变
- [ ] 撤回线上文章时，在同一事务中保留活动 Revision 内容、清除提交信息与预约并撤销审核资格，回到 DRAFT；若轮询与撤回并发，已撤回状态不得被发布，残留预约仅作为竞态兜底作废并留痕；已撤回文章无活动 Revision 时，开始编辑以最近 PublishedVersion 为基准创建新的 Revision
- [ ] 差异接口 `GET /api/admin/sites/{siteCode}/articles/{articleId}/diff` 比较当前 PublishedVersion 与活动 Revision；无线上基准时 `baseline: null` 并把当前字段视为新增，无活动 Revision 时返回 409 `ARTICLE_DIFF_NOT_AVAILABLE`
- [ ] 差异包含 LF 归一化后的正文行级 `UNCHANGED`/`ADDED`/`REMOVED` 片段、两份完整 Markdown、字段级旧值/新值、标签新增/移除/当前集合、引用 ID 与展示信息、Article 和 Revision 版本号；不比较 HTML，不保存永久差异快照
- [ ] 差异可由文章作者、拥有 `article:readAny` 的本站工作人员及可访问该待审队列项的 AUDITOR 查看；跨站访问为 404。历史 Revision/PV 读取仍要求 `revision:readHistory`
- [ ] 审核队列与后台文章详情同时提供旧线上内容、活动 Revision 和发布场景；列表返回 `publicationState`、`pendingRevisionReviewState`、`hasUnpublishedChanges`、`pendingPublishAt`
- [ ] `ReviewRecord` 关联 Revision ID 和审核时版本号，保留提交说明快照；增加 `publicationType`：`INITIAL_PUBLICATION`、`CONTENT_UPDATE`、`REPUBLISH`，非发布动作为空；不复制差异文本
- [ ] 软删除仍在线或有已通过待生效 Revision 的文章时被拒；撤回文章允许 ADMIN 直接软删，其活动 Revision 一并失效，历史 Revision、PublishedVersion 与 ReviewRecord 保留但不可从默认查询读取
- [ ] 旧数据迁移保留现有 Revision ID；若现有 Revision 与当前 PublishedVersion 内容相同，将该 Revision 关联为不可变历史 Revision；若两者不同，保留现有 Revision 为活动编辑版本，并为当前 PublishedVersion 创建或关联对应的不可变历史快照；没有 PublishedVersion 的文章保留草稿 Revision；不伪造历史审核记录或差异快照
- [ ] 迁移后 Flyway 从空库可执行，`ddl-auto=none` 保持；真实 HTTP 接缝测试覆盖旧版可见性、立即替换、预约/作废、撤回、差异、权限、乐观锁、slug 固定、跨站隔离和软删

## Comments

本工单落实 `docs/adr/0015-published-article-revision-update.md`。它扩展已完成工单 08–11 的现行设计，取代“一篇文章最多一份 Revision”“更新已发布内容前必须撤回”及预约作废保留 APPROVED 状态等旧规则。
