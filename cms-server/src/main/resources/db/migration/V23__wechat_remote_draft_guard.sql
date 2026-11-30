-- 草稿修改检测：记录公众号侧草稿的 update_time；同步前比对，远端更新更晚时要求显式确认。
-- confirm_overwrite_remote 固化在任务上，执行器在事务外读取，避免在同步入口里发起 HTTP。

alter table wechat_article_link
    add column remote_updated_at timestamptz;

alter table wechat_sync_job
    add column confirm_overwrite_remote boolean not null default false;
