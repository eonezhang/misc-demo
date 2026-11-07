-- 工单 14：媒体删除保护。删除是软删（停用）——行保留，只写 deleted_at；所有读取
-- 都过滤掉已删除行（媒体库列表、正文地址拼装、结构性引用校验、提审硬校验），因此
-- 删除后的媒体对前台与后台都等同于"不存在/已停用"。
--
-- 行必须保留：article_revision 与 published_version 的 cover_media_id、seo_share_image_id
-- 是指向 media_asset 的外键，而文章软删只写 article.deleted_at，这些 Revision /
-- PublishedVersion 行仍在库里。物理删除会撞外键，也会让"文章软删后其引用不再阻塞删除"
-- 无法成立。真正被移除的是文件本身：由存储端口删掉原图与缩略图，业务代码不碰文件系统。
alter table media_asset
    add column deleted_at timestamptz;
