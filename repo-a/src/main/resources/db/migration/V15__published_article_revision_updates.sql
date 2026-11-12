-- 工单 16：已发布文章的活动 Revision 与已完成历史 Revision 分离。
-- 旧数据全部先视为活动 Revision；发布路径在同一事务中将其标记为历史。
alter table article_revision
    add column active boolean not null default true;

alter table article_revision
    drop constraint uq_article_revision_article;
create unique index uq_article_revision_active_article
    on article_revision (article_id)
    where active;

create index idx_article_revision_active on article_revision (site_id, article_id) where active;

-- PublishedVersion 保存完整的线上快照；栏目与标签也必须随快照切换，避免审核前泄漏编辑中的结构属性。
alter table published_version
    add column column_id bigint;

alter table published_version
    add constraint fk_published_version_column foreign key (column_id) references site_column (id);

create table published_version_tag (
    site_id bigint not null,
    published_version_id bigint not null,
    tag_id bigint not null,
    primary key (published_version_id, tag_id),
    constraint fk_published_version_tag_site foreign key (site_id) references site (id),
    constraint fk_published_version_tag_version foreign key (published_version_id) references published_version (id),
    constraint fk_published_version_tag_tag foreign key (tag_id) references site_tag (id)
);

create table article_revision_tag (
    site_id bigint not null,
    revision_id bigint not null,
    tag_id bigint not null,
    primary key (revision_id, tag_id),
    constraint fk_article_revision_tag_site foreign key (site_id) references site (id),
    constraint fk_article_revision_tag_revision foreign key (revision_id) references article_revision (id),
    constraint fk_article_revision_tag_tag foreign key (tag_id) references site_tag (id)
);

-- 旧的 article_tag 关系代表当时唯一 Revision；复制到活动 Revision 和当前线上快照。
insert into article_revision_tag(site_id, revision_id, tag_id)
select a.site_id, r.id, at.tag_id
  from article_tag at
  join article a on a.id = at.article_id
  join article_revision r on r.article_id = a.id and r.active;

insert into published_version_tag(site_id, published_version_id, tag_id)
select pv.site_id, pv.id, at.tag_id
  from published_version pv
  join article_tag at on at.article_id = pv.article_id
 where pv.superseded_at is null;

alter table review_record
    add column revision_version bigint;

alter table review_record
    add column publication_type varchar(32);

alter table review_record
    add constraint ck_review_record_publication_type check (
        publication_type is null or publication_type in ('INITIAL_PUBLICATION', 'CONTENT_UPDATE', 'REPUBLISH'));
