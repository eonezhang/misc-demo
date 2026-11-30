-- 公众号同步：站点账号设置、文章外部身份、持久化任务与图片缓存。
-- schema 的唯一权威仍是 Flyway；应用侧 ddl-auto=none。

create table wechat_account (
    site_id                 bigint primary key references site (id),
    enabled                 boolean       not null,
    default_author          varchar(8),
    comment_enabled         boolean       not null,
    only_fans_can_comment   boolean       not null,
    version                 bigint        not null,
    updated_by              bigint        not null default 0,
    last_verified_at        timestamptz,
    last_verification_error varchar(64),
    created_at              timestamptz   not null,
    updated_at              timestamptz   not null
);

create table wechat_article_link (
    id               bigint generated always as identity primary key,
    site_id          bigint        not null references site (id),
    article_id       bigint        not null,
    synced_version   bigint        not null default 0,
    remote_media_id  varchar(128),
    remote_article_id varchar(128),
    remote_url       varchar(2048),
    publish_status   varchar(32)   not null default 'NONE',
    last_synced_at   timestamptz,
    last_error_code  varchar(64),
    content_hash     varchar(64),
    created_at       timestamptz   not null,
    updated_at       timestamptz   not null,
    constraint uq_wechat_link_article unique (site_id, article_id)
);

create table wechat_sync_job (
    id                bigint generated always as identity primary key,
    site_id           bigint        not null references site (id),
    article_id        bigint        not null,
    operation         varchar(32)   not null,
    dedupe_key        varchar(256)  not null,
    state             varchar(16)   not null,
    attempts          integer       not null default 0,
    lease_expires_at  timestamptz,
    next_attempt_at   timestamptz   not null,
    retry_of_job_id   bigint,
    remote_media_id   varchar(128),
    remote_article_id varchar(128),
    remote_url        varchar(2048),
    imported_article_id bigint,
    publish_status    varchar(32)   not null default 'NONE',
    error_code        varchar(64),
    error_message     varchar(500),
    created_by        bigint        not null,
    created_at        timestamptz   not null,
    started_at        timestamptz,
    completed_at      timestamptz,
    constraint fk_wechat_job_retry foreign key (retry_of_job_id)
        references wechat_sync_job (id),
    constraint ck_wechat_job_state check
        (state in ('PENDING', 'RUNNING', 'SUCCEEDED', 'FAILED', 'UNKNOWN')),
    constraint ck_wechat_job_operation check
        (operation in ('SYNC_DRAFT', 'UPDATE_DRAFT', 'SUBMIT_PUBLICATION', 'DELETE_DRAFT', 'IMPORT_ARTICLE'))
);

-- 同一 dedupe key 上只允许一个活动任务；FAILED/UNKNOWN 的历史任务可以共存。
create unique index uq_wechat_job_active
    on wechat_sync_job (dedupe_key)
    where state in ('PENDING', 'RUNNING');
create index idx_wechat_job_due
    on wechat_sync_job (next_attempt_at, id)
    where state = 'PENDING';
create index idx_wechat_job_lease
    on wechat_sync_job (lease_expires_at, id)
    where state = 'RUNNING';
create index idx_wechat_job_site_article
    on wechat_sync_job (site_id, article_id, id desc);

create table wechat_image_cache (
    id            bigint generated always as identity primary key,
    site_id       bigint        not null references site (id),
    media_asset_id bigint       not null,
    content_hash  varchar(64)   not null,
    remote_value  varchar(2048) not null,
    created_at    timestamptz   not null,
    constraint uq_wechat_image_cache unique (site_id, media_asset_id, content_hash)
);

-- 权限是数据：默认只给站点级角色，平台独占权限不涉及公众号。
insert into role_permission (role, permission) values
    ('EDITOR', 'wechat:read'),
    ('EDITOR', 'wechat:sync'),
    ('EDITOR', 'wechat:import'),
    ('AUDITOR', 'wechat:read'),
    ('AUDITOR', 'wechat:publish'),
    ('ADMIN', 'wechat:read'),
    ('ADMIN', 'wechat:sync'),
    ('ADMIN', 'wechat:publish'),
    ('ADMIN', 'wechat:import'),
    ('ADMIN', 'wechat:accountManage')
on conflict (role, permission) do nothing;
