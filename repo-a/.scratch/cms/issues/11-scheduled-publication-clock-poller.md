# 11: 预约发布 — 时钟、轮询与补偿

**What to build:** AUDITOR 在认可时给出一个未来的发布时间，形成 `ScheduledPublication`；到期由每 30 秒一轮的数据库轮询推进为已上线，多实例并发只发一次，停机错过的立即补发（ADR-0006）。测试用 `Clock` 接缝向前拨时间，绝不靠 sleep。

**Blocked by:** 10 上线与站点前台读取 — 遮蔽、阅读量、撤回与软删

**Status:** ready-for-agent

- [x] 认可时可附一个未来时间；不附则立即上线（工单 10 的行为不回归）
- [x] 带预约时间的认可在到期前**不产生线上可见内容**，前台读该 slug 仍是 404
- [x] 预约时间挂在被认可的那份 Revision 上，且以 UTC 瞬时存储
- [x] 预约窗口校验：早于当前时间 +2 分钟或晚于 +90 天均被拒并说明合法区间
- [x] 把 `Clock` 拨过预约时间并触发轮询入口后，内容上线且留痕记录发布时刻
- [x] 同一批到期内容被并发触发轮询（同一上下文内两个并行调用）时只发布一次，不产生重复的 `PublishedVersion` 或重复留痕
- [x] 应用停机模拟（时间被拨过数小时后再触发轮询）时，错过的预约立即补发
- [x] 到期时该文章已撤回，则预约作废、时间被清空、`ReviewRecord` 记一条"预约发布作废"，不报错不重试
- [x] 到期时其站点已停用，处置与上一条相同
- [x] 未上线的已通过内容不提供撤回，只提供"作废预约"：清空时间、状态仍为已通过、留痕记录作废
- [x] 修改站点时区不改变任何已存预约的实际触发时刻（用同一瞬时前后对比验证）

## Comments

实现落点（`./gradlew test` 全套件 204 条测试全绿，含本工单新增 10 条，需 docker 在跑）：

- **表**（`V12__scheduled_publication.sql`）：`article_revision` 增加 `publish_at`（timestamptz，UTC 瞬时），只为有预约的行建部分索引；`review_record.conclusion` 放开到 `PUBLISH`（预约到点上线，记录真正的发布时刻）与 `SCHEDULE_VOIDED`（预约作废）。
- **领域**：`ScheduledPublication` 负责 +2 分钟到 +90 天的窗口校验并携带合法区间；`Revision` 持有 `publishAt`，`approve(publishAt, …)` 在校验通过后把时间挂在这份内容上，`markPublished` 清空时间并保持已通过，`voidSchedule` 只清时间、保留当前审核阶段。撤回把内容退回草稿但**保留未执行的预约**，因此"到期时文章已撤回"有一个确定的轮询观察点，而不是在撤回动作里顺手抹掉（ADR-0006）。
- **认可分支**：`ArticleReviewService` 在预约为空时走工单 10 的立即上线；非空时只推进审核阶段与版本、不写 `PublishedVersion`，前台在到期前仍是 404。越界返回 400 `SCHEDULED_PUBLICATION_OUT_OF_WINDOW`，响应带 `earliest`/`latest`；时间格式错误返回 `PUBLISH_AT_INVALID_FORMAT`。管理员读模型增加 `publishAt`。
- **轮询**：`ScheduledPublicationPublisher.publishDue()` 是可直接调用的入口；`FOR UPDATE OF revision, article SKIP LOCKED` 原子领取 `publish_at <= now` 的到期项（单批上限 100，避免长事务），因此并发调用只发布一次、停机错过的预约在恢复后的第一轮立即补发。成功时在同一事务里推进线上状态、清空预约、冻结 `PublishedVersion` 并追加一条 `PUBLISH` 留痕。`ScheduledPublicationPoller` 每 30 秒调用它；测试通过 `cms.publication.polling-enabled=false` 关闭后台任务，直接拨 Clock 并调用入口，不 sleep。
- **作废**：到期时站点已停用、或这份内容已被撤回（审核阶段不再是已通过）→ 清空预约、留一条 `SCHEDULE_VOIDED` 留痕，不发布、不报错、不重试；反过来，已撤回后重新提审并预约通过的内容仍是已通过，到期正常上线（WITHDRAWN → PUBLISHED）。`POST /api/admin/sites/{siteCode}/articles/{articleId}/scheduled-publication/void` 需 `article:approve`，只清空待执行的预约并留痕，状态仍为已通过；没有待作废预约时 409 `ARTICLE_SCHEDULE_CONFLICT`。未上线的已通过内容撤回仍返回 409，只提供作废预约。
- **时区**：预约只存 `Instant`；站点 `timezone` 只影响录入与展示。测试把同一预约在 Asia/Shanghai 与 America/New_York 下前后对比，触发瞬时不变。
- **测试**（`ScheduledPublicationApiTest`，10 条）：未来时间不立即上线、窗口与合法区间、到点发布与 PUBLISH 留痕、时区不变、两个并行轮询只发一次、停机数小时补发、已上线内容预约再发布、撤回后预约作废、撤回后重新预约上线、停用站点作废、手动作废与撤回被拒。
