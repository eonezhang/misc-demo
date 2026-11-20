-- 审核队列按文章取同一状态下最新 Revision（max(id) 相关子查询），索引按 article_id 分组并以 id 倒序。
create index idx_article_revision_state_article_latest
    on article_revision (site_id, review_state, article_id, id desc);
