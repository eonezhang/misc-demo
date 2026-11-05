-- 站点配置的十二个键，每站点每键一行、各自带版本号（spec: SiteConfig 项）。
-- 未配置的键没有行："缺失"与"配置成空串"因此可区分。值以 JSON 文本存储，
-- 类型由 domain 的 SiteConfigValue 与 SiteConfigKey.ValueKind 裁定。
create table site_config_item (
    id          bigint generated always as identity primary key,
    site_id     bigint      not null,
    config_key  varchar(64) not null,
    value_json  text        not null,
    version     bigint      not null,
    updated_by  bigint      not null,
    updated_at  timestamptz not null,
    constraint fk_site_config_item_site foreign key (site_id) references site (id),
    constraint fk_site_config_item_updated_by foreign key (updated_by) references staff_account (id),
    constraint uq_site_config_item unique (site_id, config_key)
);

-- 配置变更留痕：只增不改。old_value_json 在首次写入时为空；
-- 不给 update/delete 入口，仓储端口也只有 append 与查询。
create table site_config_change (
    id              bigint generated always as identity primary key,
    site_id         bigint      not null,
    config_key      varchar(64) not null,
    old_value_json  text,
    new_value_json  text        not null,
    changed_by      bigint      not null,
    changed_at      timestamptz not null,
    constraint fk_site_config_change_site foreign key (site_id) references site (id),
    constraint fk_site_config_change_changed_by foreign key (changed_by) references staff_account (id)
);

create index idx_site_config_change_site_time
    on site_config_change (site_id, changed_at desc, id desc);
