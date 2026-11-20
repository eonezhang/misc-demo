-- 后台账号：全局唯一，登录名不随站点重复；账号不做物理删除，只能停用。
create table staff_account (
    id             bigint generated always as identity primary key,
    username       varchar(64)  not null,
    password_hash  varchar(100) not null,
    enabled        boolean      not null default true,
    platform_role  varchar(32),
    created_at     timestamptz  not null,
    constraint uq_staff_account_username unique (username)
);
