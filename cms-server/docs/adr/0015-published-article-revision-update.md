# 已发布文章通过 Revision 无感更新

Status: accepted

已发布文章的后续修改必须先写入新的活动 `Revision`，而不是直接改动当前 `PublishedVersion`。审核、差异查看和预约生效前，公开接口始终只返回旧的 `PublishedVersion`；审核通过后，立即或在预约到期时，在同一事务中用新的 Revision 替换当前 PublishedVersion。

## Considered Options

- 先撤回文章、修改原内容、再重新上线：被否，因为编辑流程会使读者先看到文章消失，并增加运营操作成本。
- 直接修改 PublishedVersion：被否，因为审核前会把未批准内容暴露给读者，也无法可靠地表达“线上旧版本”和“待发布新版本”。
- 仅保留一份 Revision：被否，因为审核记录和已发布内容需要绑定不可变的具体版本，且下一次编辑不能修改已经审核过的内容。

## Consequences

- 一篇文章可以有多份历史 Revision，但同一时间最多一份活动 Revision；已通过或已完成的 Revision 不再编辑。
- 标题、摘要、正文、封面、栏目、标签、访问策略和 SEO 字段一起等待审核和生效，避免线上出现新旧字段混合。
- 已发布文章首次上线后 slug 不可修改，即使随后被撤回也保持永久链接固定，以保持站外链接语义稳定；本期不支持复用旧链接。
- 新版本生效时保留一份旧 PublishedVersion 历史快照，但不提供完整版本历史、回滚或永久差异快照。
- 结构化差异只比较当前 PublishedVersion 与当前活动 Revision；前台不会暴露活动 Revision、审核状态或预约信息。
- 撤回当前线上文章时，在同一事务中保留未发布修改、清除提交资格并将活动 Revision 退回 DRAFT；若该 Revision 挂有尚未到期的预约时间，则保留 `publishAt` 交由轮询在到期时统一清空并记录一条 `SCHEDULE_VOIDED` 留痕（承接 ADR-0006）；单独作废已通过待生效预约则会立即清空预约并退回 DRAFT，两者是不同操作。站点停用时的预约同样由轮询在到期时作废。
- 迁移旧数据时保留现有 Revision ID：与当前 PublishedVersion 内容相同的 Revision 关联为历史 Revision；内容不同时保留为活动编辑版本，并为 PublishedVersion 建立或关联不可变历史快照；没有 PublishedVersion 的文章保留草稿 Revision。迁移不伪造审核记录或差异快照。
