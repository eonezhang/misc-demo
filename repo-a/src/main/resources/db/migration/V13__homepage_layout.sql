-- 工单 13：首页版式（每站点一套有序模块）与它的配置留痕。
-- 模块是版式聚合的一部分，以 JSON 文本整版存储；模块类型/条数/横幅位在领域对象构造时校验，
-- 数据库只负责"每站点一套 + 乐观锁版本 + 留痕只增不改"。
create table homepage_layout (
    id           bigint generated always as identity primary key,
    site_id      bigint      not null,
    layout_json  text        not null,
    version      bigint      not null,
    updated_by   bigint      not null,
    updated_at   timestamptz not null,
    constraint fk_homepage_layout_site foreign key (site_id) references site (id),
    constraint fk_homepage_layout_updated_by foreign key (updated_by) references staff_account (id),
    constraint uq_homepage_layout_site unique (site_id)
);

-- 版式变更留痕：只增不改，old_layout_json 在首次写入时为空。
create table homepage_layout_change (
    id               bigint generated always as identity primary key,
    site_id          bigint      not null,
    old_layout_json  text,
    new_layout_json  text        not null,
    changed_by       bigint      not null,
    changed_at       timestamptz not null,
    constraint fk_homepage_layout_change_site foreign key (site_id) references site (id),
    constraint fk_homepage_layout_change_changed_by foreign key (changed_by)
        references staff_account (id)
);

create index idx_homepage_layout_change_site_time
    on homepage_layout_change (site_id, changed_at desc, id desc);
