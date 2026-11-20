-- 工单 10：审核通过即上线、线上版本冻结、阅读计数、撤回与软删。
-- published_at 是"当前线上版本被认可的时刻"，只在审核通过时推进；view_count 是纯计数器，不参与乐观锁。
alter table article
    add column published_at timestamptz,
    add column view_count   bigint not null default 0;

-- 审核留痕新增"撤回"结论：撤回必须写理由，与其他结论一样只增不改。
alter table review_record
    drop constraint ck_review_record_conclusion;
alter table review_record
    add constraint ck_review_record_conclusion
        check (conclusion in ('APPROVE', 'REJECT', 'WITHDRAW'));

-- 线上版本（PublishedVersion）：审核通过时从被认可的 Revision 原样冻结，
-- 因此 Markdown 与 HTML 与来源内容完全一致，读路径不再渲染。
-- superseded_at 为空的那一行是当前生效版本；至多再保留一份历史快照，更旧的在下一次发布时清掉。
create table published_version (
    id                  bigint generated always as identity primary key,
    site_id             bigint       not null,
    article_id          bigint       not null,
    revision_id         bigint       not null,
    title               varchar(200) not null,
    summary             text         not null,
    body_markdown       text         not null,
    body_html           text         not null,
    cover_media_id      bigint,
    access_policy       varchar(16)  not null,
    seo_title           varchar(70),
    seo_description     varchar(170),
    seo_keywords        text,
    seo_share_image_id  bigint,
    published_at        timestamptz  not null,
    superseded_at       timestamptz,
    constraint fk_published_version_site foreign key (site_id) references site (id),
    constraint fk_published_version_article foreign key (article_id) references article (id),
    constraint fk_published_version_revision foreign key (revision_id) references article_revision (id),
    constraint fk_published_version_cover foreign key (cover_media_id) references media_asset (id),
    constraint fk_published_version_seo_share_image foreign key (seo_share_image_id)
        references media_asset (id),
    constraint ck_published_version_access_policy
        check (access_policy in ('FREE', 'SUBSCRIBED'))
);

-- 一篇文章同时只有一个当前生效版本；发布时由仓储层把旧的标记为历史。
create unique index uq_published_version_current
    on published_version (article_id)
    where superseded_at is null;

create index idx_published_version_article
    on published_version (article_id, published_at desc, id desc);

-- 站点前台的"已上线文章"筛选与排序：站点 + 线上状态 + 发布时间，软删的行不进任何列表。
create index idx_article_publication
    on article (site_id, publication_state, published_at desc, id desc)
    where deleted_at is null;
