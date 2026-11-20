-- 栏目树（工单 05）：最多两层、站点内标识唯一、跨站点可重复。
-- 导航由栏目直接生成，系统里没有独立的菜单实体。
create table site_column (
    id          bigint generated always as identity primary key,
    site_id     bigint      not null,
    column_code varchar(80) not null,
    name        varchar(50) not null,
    parent_id   bigint,
    sort_order  integer     not null,
    enabled     boolean     not null,
    version     bigint      not null,
    updated_by  bigint      not null,
    updated_at  timestamptz not null,
    constraint fk_site_column_site foreign key (site_id) references site (id),
    constraint fk_site_column_parent foreign key (parent_id) references site_column (id),
    constraint fk_site_column_updated_by foreign key (updated_by) references staff_account (id),
    constraint uq_site_column_code unique (site_id, column_code)
);

create index idx_site_column_site_order
    on site_column (site_id, sort_order, id);
