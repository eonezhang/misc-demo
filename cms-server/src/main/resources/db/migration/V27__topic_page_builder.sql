create table topic (
    id bigint generated always as identity primary key,
    site_id bigint not null references site(id),
    slug varchar(80),
    publication_state varchar(24) not null,
    published_at timestamptz,
    author_id bigint not null references staff_account(id),
    version bigint not null,
    created_by bigint not null references staff_account(id),
    updated_by bigint not null references staff_account(id),
    created_at timestamptz not null,
    updated_at timestamptz not null,
    deleted_at timestamptz,
    constraint ck_topic_publication_state check (publication_state in ('NOT_PUBLISHED','PUBLISHED','WITHDRAWN'))
);
create unique index uq_topic_slug_active on topic(site_id, slug) where deleted_at is null and slug is not null;
create index idx_topic_site_updated on topic(site_id, updated_at desc, id desc);
create table topic_revision (
    id bigint generated always as identity primary key,
    site_id bigint not null references site(id),
    topic_id bigint not null references topic(id),
    content_json jsonb not null,
    review_state varchar(16) not null,
    submitted_at timestamptz,
    submitted_by bigint references staff_account(id),
    submission_note text,
    publish_at timestamptz,
    version bigint not null,
    active boolean not null default true,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    updated_by bigint not null references staff_account(id),
    constraint ck_topic_review_state check (review_state in ('DRAFT','IN_REVIEW','APPROVED','REJECTED'))
);
create unique index uq_topic_revision_active on topic_revision(topic_id) where active;
create index idx_topic_revision_review on topic_revision(site_id, review_state);
create index idx_topic_revision_due on topic_revision(publish_at) where review_state='APPROVED' and publish_at is not null;
create table published_topic_version (
    id bigint generated always as identity primary key,
    site_id bigint not null references site(id),
    topic_id bigint not null references topic(id),
    revision_id bigint not null references topic_revision(id),
    content_json jsonb not null,
    published_at timestamptz not null,
    superseded_at timestamptz
);
create unique index uq_published_topic_current on published_topic_version(topic_id) where superseded_at is null;
create table topic_media_reference (
    site_id bigint not null references site(id),
    owner_type varchar(24) not null,
    owner_id bigint not null,
    media_id bigint not null references media_asset(id),
    constraint ck_topic_media_owner check (owner_type in ('REVISION','PUBLISHED_VERSION')),
    unique(owner_type, owner_id, media_id)
);
create index idx_topic_media_reference_media on topic_media_reference(site_id, media_id);
create table topic_review_record (
    id bigint generated always as identity primary key,
    site_id bigint not null references site(id),
    topic_id bigint not null references topic(id),
    revision_id bigint not null references topic_revision(id),
    revision_version bigint not null,
    actor_id bigint not null references staff_account(id),
    conclusion varchar(24) not null,
    reason text,
    publication_type varchar(16),
    created_at timestamptz not null
);
create index idx_topic_record_site_created on topic_review_record(site_id, created_at desc);
create index idx_topic_record_topic_created on topic_review_record(topic_id, created_at);

insert into rbac_role_template_permission(role_code, permission) values
 ('EDITOR','topic:create'),('EDITOR','topic:update'),('EDITOR','topic:submit'),
 ('EDITOR','topic:withdrawSubmission'),('EDITOR','topic:readAny'),('EDITOR','topic:readHistory'),
 ('AUDITOR','topic:readAny'),('AUDITOR','topic:approve'),('AUDITOR','topic:reject'),
 ('AUDITOR','topic:withdraw'),('AUDITOR','topic:cancelScheduledPublication'),('AUDITOR','topic:readHistory'),
 ('ADMIN','topic:readAny'),('ADMIN','topic:delete'),('ADMIN','topic:withdraw');
insert into rbac_role_permission(role_id, permission)
select role.id, template.permission from rbac_role role
join rbac_role_template_permission template on template.role_code=role.code
where template.permission like 'topic:%'
on conflict do nothing;
