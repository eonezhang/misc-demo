create table rbac_role_template_permission (
    role_code  varchar(64) not null,
    permission varchar(64) not null,
    primary key (role_code, permission)
);

insert into rbac_role_template_permission (role_code, permission) values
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
    ('EDITOR', 'wechat:read'),
    ('EDITOR', 'wechat:sync'),
    ('EDITOR', 'wechat:import'),
    ('AUDITOR', 'article:readAny'),
    ('AUDITOR', 'article:approve'),
    ('AUDITOR', 'article:reject'),
    ('AUDITOR', 'article:withdraw'),
    ('AUDITOR', 'article:cancelScheduledPublication'),
    ('AUDITOR', 'media:readAny'),
    ('AUDITOR', 'revision:readHistory'),
    ('AUDITOR', 'reviewRecord:read'),
    ('AUDITOR', 'wechat:read'),
    ('AUDITOR', 'wechat:publish'),
    ('ADMIN', 'article:withdraw'),
    ('ADMIN', 'article:delete'),
    ('ADMIN', 'article:readAny'),
    ('ADMIN', 'column:manage'),
    ('ADMIN', 'siteConfig:manage'),
    ('ADMIN', 'staffAccount:manage'),
    ('ADMIN', 'role:manage'),
    ('ADMIN', 'tag:rename'),
    ('ADMIN', 'tag:merge'),
    ('ADMIN', 'tag:deactivate'),
    ('ADMIN', 'tag:delete'),
    ('ADMIN', 'media:delete'),
    ('ADMIN', 'media:upload'),
    ('ADMIN', 'reviewRecord:read'),
    ('ADMIN', 'wechat:read'),
    ('ADMIN', 'wechat:sync'),
    ('ADMIN', 'wechat:publish'),
    ('ADMIN', 'wechat:import'),
    ('ADMIN', 'wechat:accountManage');

create table rbac_role (
    id       bigint generated always as identity primary key,
    site_id  bigint not null references site (id),
    code     varchar(64) not null,
    name     varchar(120) not null,
    built_in boolean not null,
    version  bigint not null default 0,
    constraint uq_rbac_role_site_code unique (site_id, code),
    constraint uq_rbac_role_site_id unique (site_id, id)
);

create table rbac_role_permission (
    role_id    bigint not null references rbac_role (id) on delete cascade,
    permission varchar(64) not null,
    primary key (role_id, permission)
);

alter table site_membership
    add column role_version bigint not null default 0,
    add constraint uq_site_membership_site_id unique (site_id, id);

create table rbac_membership_role (
    site_id       bigint not null,
    membership_id bigint not null,
    role_id       bigint not null,
    primary key (membership_id, role_id),
    constraint fk_rbac_assignment_membership foreign key (site_id, membership_id)
        references site_membership (site_id, id) on delete cascade,
    constraint fk_rbac_assignment_role foreign key (site_id, role_id)
        references rbac_role (site_id, id)
);

insert into rbac_role (site_id, code, name, built_in)
select site.id, roles.code, roles.code, true
from site
cross join (values ('EDITOR'), ('AUDITOR'), ('ADMIN')) as roles(code);

insert into rbac_role_permission (role_id, permission)
select role.id, template.permission
from rbac_role role
join rbac_role_template_permission template on template.role_code = role.code;

insert into rbac_membership_role (site_id, membership_id, role_id)
select membership.site_id, membership.id, role.id
from site_membership membership
join rbac_role role on role.site_id = membership.site_id and role.code = membership.role;