-- 工单 16：补回「发布时冻结栏目与标签」之前上线的线上版本快照。
-- V15 只回填了迁移当时已存在的 published_version；此后产生、且早于发布路径冻结逻辑的
-- 线上版本没有任何冻结标签，后台差异接口会把它们的线上基准算成空集。
-- 判据 pv.column_id is null：新发布路径总会写入该列，只有旧版本为空。
insert into published_version_tag(site_id, published_version_id, tag_id)
select a.site_id, pv.id, at.tag_id
  from published_version pv
  join article a on a.id = pv.article_id and a.site_id = pv.site_id
  join article_tag at on at.article_id = a.id and at.site_id = a.site_id
 where pv.superseded_at is null
   and pv.column_id is null
   and not exists (select 1 from published_version_tag existing
                    where existing.published_version_id = pv.id);

update published_version pv
   set column_id = a.column_id
  from article a
 where pv.superseded_at is null
   and pv.column_id is null
   and a.id = pv.article_id
   and a.site_id = pv.site_id;
