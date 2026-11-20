-- 工单 11：预约发布。预约时间挂在被认可的那份 Revision 上，以 UTC 瞬时（timestamptz）保存；
-- 站点时区只影响录入与展示，读取与比较都按瞬时进行，因此改时区不会改变触发时刻（ADR-0006）。
alter table article_revision
    add column publish_at timestamptz;

-- 轮询每 30 秒按 publish_at <= now 取到期项（FOR UPDATE SKIP LOCKED），
-- 只为仍有预约的行建索引，避免扫描整张内容表。
create index idx_article_revision_due
    on article_revision (publish_at, id)
    where publish_at is not null;

-- 审核留痕新增两种结论：预约到点上线（记录真正的发布时刻）与预约作废。
alter table review_record
    drop constraint ck_review_record_conclusion;
alter table review_record
    add constraint ck_review_record_conclusion
        check (conclusion in ('APPROVE', 'REJECT', 'WITHDRAW', 'PUBLISH', 'SCHEDULE_VOIDED'));
