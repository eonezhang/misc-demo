-- 工单 06：标签词表（站点内按归一化名称唯一）与"文章引用标签"的关联。
-- 名字只在 site_tag 这一处，文章按 tag id 引用，因此改名对所有引用即时可见、合并可整批转移。
create table site_tag (
    id               bigint generated always as identity primary key,
    site_id          bigint       not null,
    name             varchar(30)  not null,
    -- 小写折叠可能让码点数变多（如土耳其语 İ），留出余量避免库层截断。
    normalized_name  varchar(120) not null,
    enabled          boolean      not null,
    version          bigint       not null,
    updated_by       bigint       not null,
    updated_at       timestamptz  not null,
    constraint fk_site_tag_site foreign key (site_id) references site (id),
    constraint fk_site_tag_updated_by foreign key (updated_by) references staff_account (id),
    constraint uq_site_tag_normalized_name unique (site_id, normalized_name)
);

create index idx_site_tag_site on site_tag (site_id, id);

-- 文章与标签的关联：一篇文章可挂多个标签，一个标签可被多篇文章引用。
-- 唯一约束让合并转移引用时按文章去重；article_id 的外键在工单 08 建 article 表后补上
-- （本工单尚无文章聚合，关联由测试与后续写路径经仓储端口写入，绝不建悬空文章实体）。
create table article_tag (
    site_id     bigint not null,
    article_id  bigint not null,
    tag_id      bigint not null,
    constraint fk_article_tag_site foreign key (site_id) references site (id),
    constraint fk_article_tag_tag foreign key (tag_id) references site_tag (id),
    constraint uq_article_tag unique (site_id, article_id, tag_id)
);

create index idx_article_tag_tag on article_tag (site_id, tag_id);
