-- 工单 08：文章聚合与它唯一的一份编辑中内容（Revision）。
-- 两份状态彼此独立：article.publication_state 是线上事实，article_revision.review_state 是这份内容的审核阶段。
-- 一篇文章同时最多一份 Revision，由 uq_article_revision_article 裁定。
create table article (
    id                 bigint generated always as identity primary key,
    site_id            bigint      not null,
    slug               varchar(80),
    column_id          bigint,
    publication_state  varchar(24) not null,
    author_id          bigint      not null,
    version            bigint      not null,
    created_by         bigint      not null,
    updated_by         bigint      not null,
    created_at         timestamptz not null,
    updated_at         timestamptz not null,
    deleted_at         timestamptz,
    constraint fk_article_site foreign key (site_id) references site (id),
    constraint fk_article_column foreign key (column_id) references site_column (id),
    constraint fk_article_author foreign key (author_id) references staff_account (id),
    constraint fk_article_created_by foreign key (created_by) references staff_account (id),
    constraint fk_article_updated_by foreign key (updated_by) references staff_account (id),
    constraint ck_article_publication_state
        check (publication_state in ('NOT_PUBLISHED', 'PUBLISHED', 'WITHDRAWN'))
);

-- slug 人工填写、站点内唯一；软删（DELETED）的文章释放 slug 供复用，因此唯一性只覆盖未删除行。
-- 草稿允许暂不填 slug（"只填标题也能存下"），PostgreSQL 的唯一索引允许多个 null。
create unique index uq_article_slug_active
    on article (site_id, slug)
    where deleted_at is null and slug is not null;

create index idx_article_site_updated on article (site_id, updated_at desc, id desc);
create index idx_article_site_column on article (site_id, column_id);

create table article_revision (
    id                   bigint generated always as identity primary key,
    site_id              bigint       not null,
    article_id           bigint       not null,
    title                varchar(200) not null,
    summary              text         not null,
    body_markdown        text         not null,
    body_html            text         not null,
    cover_media_id       bigint,
    access_policy        varchar(16)  not null,
    seo_title            varchar(70),
    seo_description      varchar(170),
    seo_keywords         text,
    seo_share_image_id   bigint,
    review_state         varchar(16)  not null,
    version              bigint       not null,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null,
    updated_by           bigint       not null,
    constraint fk_article_revision_site foreign key (site_id) references site (id),
    constraint fk_article_revision_article foreign key (article_id) references article (id),
    constraint fk_article_revision_cover foreign key (cover_media_id) references media_asset (id),
    constraint fk_article_revision_seo_share_image foreign key (seo_share_image_id) references media_asset (id),
    constraint fk_article_revision_updated_by foreign key (updated_by) references staff_account (id),
    constraint uq_article_revision_article unique (article_id),
    constraint ck_article_revision_review_state
        check (review_state in ('DRAFT', 'IN_REVIEW', 'REJECTED', 'APPROVED')),
    constraint ck_article_revision_access_policy
        check (access_policy in ('FREE', 'SUBSCRIBED'))
);

create index idx_article_revision_site_state on article_revision (site_id, review_state);

-- 工单 06 建的 article_tag 在工单 08 补上文章外键：引用必须指向真实存在的文章。
alter table article_tag
    add constraint fk_article_tag_article foreign key (article_id) references article (id);
