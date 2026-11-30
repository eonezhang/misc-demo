-- 发布提交是异步的：保存 publish_id 与上次查询时间，后台轮询 freepublish/get 回填最终状态。
-- publish_checked_at 同时作为轮询游标，失败也会推进，避免单个账号拖住整批。

alter table wechat_article_link
    add column publish_id varchar(128),
    add column publish_checked_at timestamptz;

create index idx_wechat_link_publishing
    on wechat_article_link (publish_checked_at nulls first, id)
    where publish_status = 'PUBLISHING';
