create table search_submission_outbox (
    id                 bigint generated always as identity primary key,
    site_id            bigint        not null,
    site_code          varchar(64)   not null,
    source_type        varchar(32)   not null,
    source_id          bigint        not null,
    change_type        varchar(16)   not null,
    public_url         varchar(2048) not null,
    source_version     bigint        not null,
    engine_code        varchar(64)   not null,
    state              varchar(16)   not null,
    attempts           integer       not null default 0,
    next_attempt_at    timestamptz   not null,
    lease_expires_at   timestamptz,
    http_status        integer,
    last_result_code   varchar(64),
    last_message       varchar(500),
    occurred_at        timestamptz   not null,
    created_at         timestamptz   not null,
    last_attempt_at    timestamptz,
    completed_at       timestamptz,
    constraint fk_search_submission_site foreign key (site_id) references site (id),
    constraint ck_search_submission_change_type
        check (change_type in ('UPSERT', 'REMOVE')),
    constraint ck_search_submission_state
        check (state in ('PENDING', 'PROCESSING', 'RETRY', 'SUCCEEDED', 'FAILED')),
    constraint uq_search_submission_intent_engine
        unique (site_id, source_type, source_id, source_version, change_type, engine_code)
);

create index idx_search_submission_due
    on search_submission_outbox (next_attempt_at, id)
    where state in ('PENDING', 'RETRY');

create index idx_search_submission_processing_lease
    on search_submission_outbox (lease_expires_at, id)
    where state = 'PROCESSING';
