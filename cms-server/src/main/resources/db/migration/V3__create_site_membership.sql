-- 后台账号在站点内的角色（GLOSSARY: SiteMembership）。同一个人可在不同站点持有不同角色；
-- 没有成员关系就看不见这个站点，接口统一 404。一个账号在一个站点只能有一个角色。
create table site_membership (
    id                bigint generated always as identity primary key,
    site_id           bigint      not null,
    staff_account_id  bigint      not null,
    role              varchar(16) not null,
    created_at        timestamptz not null,
    constraint fk_site_membership_site foreign key (site_id) references site (id),
    constraint fk_site_membership_staff_account foreign key (staff_account_id) references staff_account (id),
    constraint uq_site_membership unique (site_id, staff_account_id)
);

-- /api/admin/me 与"这个账号在哪些站点上"按账号查，反向索引单独建。
create index idx_site_membership_staff_account on site_membership (staff_account_id);
