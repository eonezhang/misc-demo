-- 工单 09：提审、审核队列与审核留痕。
-- 待审内容要能按提交时间排队，因此提交人/时刻/说明挂在 Revision 上（同一份内容只保留最近一次提审）。
alter table article_revision
    add column submitted_at    timestamptz,
    add column submitted_by    bigint,
    add column submission_note text,
    add constraint fk_article_revision_submitted_by foreign key (submitted_by)
        references staff_account (id);

create index idx_article_revision_queue
    on article_revision (site_id, review_state, submitted_at desc, id desc);

-- 审核留痕：谁审的、何时、结论、理由，以及被审那次提交的说明快照。只增不改。
-- 结论列刻意只放开认可与打回；工单 10 的撤回理由与预约作废会以新迁移扩展取值。
create table review_record (
    id              bigint generated always as identity primary key,
    site_id         bigint      not null,
    article_id      bigint      not null,
    revision_id     bigint      not null,
    reviewer_id     bigint      not null,
    conclusion      varchar(16) not null,
    reason          text,
    submission_note varchar(500),
    reviewed_at     timestamptz not null,
    constraint fk_review_record_site foreign key (site_id) references site (id),
    constraint fk_review_record_article foreign key (article_id) references article (id),
    constraint fk_review_record_revision foreign key (revision_id) references article_revision (id),
    constraint fk_review_record_reviewer foreign key (reviewer_id) references staff_account (id),
    constraint ck_review_record_conclusion check (conclusion in ('APPROVE', 'REJECT'))
);

create index idx_review_record_article on review_record (article_id, reviewed_at desc, id desc);
