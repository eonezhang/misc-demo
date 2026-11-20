-- 站点聚合根（ADR-0001）：siteCode 全局唯一、只有启停开关，不做物理删除。
create table site (
    id          bigint generated always as identity primary key,
    site_code   varchar(64)  not null,
    name        varchar(200) not null,
    enabled     boolean      not null default true,
    created_at  timestamptz  not null,
    constraint uq_site_site_code unique (site_code)
);
