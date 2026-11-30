-- 公众号导入：远程文章去重与导入选项；dedupe_key 与 wechat_sync_job 的任务键一致。

create table wechat_import (
    id            bigint generated always as identity primary key,
    site_id       bigint        not null references site (id),
    source        varchar(16)   not null,
    source_id     varchar(128)  not null,
    dedupe_key    varchar(256)  not null,
    article_id    bigint,
    source_hash   varchar(64),
    requested_slug varchar(80),
    column_id     bigint,
    tag_names     jsonb         not null default '[]'::jsonb,
    created_by    bigint        not null,
    created_at    timestamptz   not null,
    constraint uq_wechat_import_source unique (site_id, source, source_id),
    constraint uq_wechat_import_dedupe unique (dedupe_key),
    constraint ck_wechat_import_source check (source in ('DRAFT', 'PUBLISHED'))
);
