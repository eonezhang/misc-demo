-- 工单 04：全局角色到权限映射、账号乐观锁元数据、账号与登录留痕。
-- 角色到权限是平台级、全局唯一的一份；三个内置角色由代码定义，库里只放映射。
create table role_permission (
    id          bigint generated always as identity primary key,
    role        varchar(16) not null,
    permission  varchar(64) not null,
    constraint uq_role_permission unique (role, permission),
    constraint ck_role_permission_role check (role in ('EDITOR', 'AUDITOR', 'ADMIN'))
);

-- 种子映射来自规格 §RBAC。它是数据而不是枚举行为：EDITOR 加上 article:approve 后
-- 审核接口就必须放行，证明判定只看 Permission。
insert into role_permission (role, permission) values
    ('EDITOR', 'article:create'),
    ('EDITOR', 'article:update'),
    ('EDITOR', 'article:submit'),
    ('EDITOR', 'article:withdrawSubmission'),
    ('EDITOR', 'article:readAny'),
    ('EDITOR', 'tag:attach'),
    ('EDITOR', 'media:upload'),
    ('EDITOR', 'media:readAny'),
    ('EDITOR', 'revision:readHistory'),
    ('EDITOR', 'reviewRecord:read'),
    ('AUDITOR', 'article:readAny'),
    ('AUDITOR', 'article:approve'),
    ('AUDITOR', 'article:reject'),
    ('AUDITOR', 'article:withdraw'),
    ('AUDITOR', 'media:readAny'),
    ('AUDITOR', 'revision:readHistory'),
    ('AUDITOR', 'reviewRecord:read'),
    ('ADMIN', 'article:withdraw'),
    ('ADMIN', 'article:delete'),
    ('ADMIN', 'article:readAny'),
    ('ADMIN', 'column:manage'),
    ('ADMIN', 'siteConfig:manage'),
    ('ADMIN', 'staffAccount:manage'),
    ('ADMIN', 'tag:rename'),
    ('ADMIN', 'tag:merge'),
    ('ADMIN', 'tag:deactivate'),
    ('ADMIN', 'tag:delete'),
    ('ADMIN', 'media:delete'),
    ('ADMIN', 'media:upload'),
    ('ADMIN', 'reviewRecord:read');

-- 账号乐观锁：五类可编辑聚合中的 StaffAccount。version 从 0 开始，last_modified_by 指向操作人。
alter table staff_account add column version bigint not null default 0;
-- 账号不做物理删除；这里允许 set null 只是为了让人工清理库时不会把留痕一起卡死。
alter table staff_account
    add column last_modified_by bigint,
    add constraint fk_staff_account_last_modified_by foreign key (last_modified_by)
        references staff_account (id) on delete set null;

-- 账号与登录留痕：只增不改；actor/subject 的用户名做快照，登录失败时账号可能根本不存在。
create table staff_audit_log (
    id                        bigint generated always as identity primary key,
    event_type                varchar(32) not null,
    actor_staff_account_id    bigint,
    actor_username            varchar(64),
    subject_staff_account_id  bigint,
    subject_username          varchar(64),
    client_ip                 varchar(64),
    detail                    varchar(500),
    occurred_at               timestamptz not null,
    constraint fk_staff_audit_log_actor foreign key (actor_staff_account_id)
        references staff_account (id) on delete set null,
    constraint fk_staff_audit_log_subject foreign key (subject_staff_account_id)
        references staff_account (id) on delete set null
);

create index idx_staff_audit_log_time on staff_audit_log (occurred_at desc, id desc);
