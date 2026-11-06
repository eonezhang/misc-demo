-- 工单 07：媒体资产。库内只存相对地址与元数据（类型、原始文件名、大小、上传者、时间），
-- 文件本身由存储端口落在与 nginx 共享的目录；对外完整地址由站点配置的媒体访问前缀拼出（ADR-0005）。
-- 原始文件名只入库供展示与筛选，不进任何路径；落盘文件名一律 UUID。
create table media_asset (
    id                          bigint generated always as identity primary key,
    site_id                     bigint        not null,
    type                        varchar(8)    not null,
    original_filename           varchar(512)  not null,
    relative_address            varchar(512)  not null,
    thumbnail_relative_address  varchar(512),
    size_bytes                  bigint        not null,
    uploader_id                 bigint        not null,
    uploaded_at                 timestamptz   not null,
    constraint fk_media_asset_site foreign key (site_id) references site (id),
    constraint fk_media_asset_uploader foreign key (uploader_id) references staff_account (id)
);

create index idx_media_asset_site_time on media_asset (site_id, uploaded_at desc, id desc);
create index idx_media_asset_site_type on media_asset (site_id, type);
create index idx_media_asset_site_uploader on media_asset (site_id, uploader_id);
