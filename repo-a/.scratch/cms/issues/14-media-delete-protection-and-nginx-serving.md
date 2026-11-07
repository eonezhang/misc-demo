# 14: 媒体删除保护与 nginx 直出

**What to build:** 把媒体生命周期的两端补齐：一是**引用即禁删**——被任何 Revision 或 `PublishedVersion` 引用的 `MediaAsset` 删不掉；二是文件由 nginx 直接对外服务，开发环境一条 compose 起来就有可用的图片地址与视频拖动，应用不再提供任何媒体读取接口（ADR-0005）。

**Blocked by:** 07 媒体上传与缩略图, 10 上线与站点前台读取 — 遮蔽、阅读量、撤回与软删

**Status:** ready-for-agent

- [x] 删除仅被草稿内容引用的媒体被拒；仅被线上版本引用的媒体被拒；无任何引用时 `media:delete` 持有者可删
- [x] 文章软删之后其对媒体的引用不再阻塞删除；撤回不解除引用（内容仍在库里）
- [x] 媒体文件一经写入不可就地替换：不存在覆盖式更新接口，改动一律是新建媒体资产
- [x] 删除媒体时其相对地址对应的文件与缩略图文件一并从存储移除（经存储端口，不在业务代码里碰文件系统）
- [x] 应用不提供任何媒体读取接口：所有指向媒体的对外地址都由"站点配置的媒体访问前缀 + 相对地址"构成，且该地址由 nginx 服务
- [x] 本仓库自有一份开发用 compose，同时提供 PostgreSQL 17、Redis 7 与 nginx，nginx 与应用共享同一上传目录
- [x] nginx 关闭目录列表：请求目录路径不返回文件清单
- [x] nginx 支持字节范围请求：对视频文件发起 Range 请求返回 206 与正确的内容范围
- [x] 上传目录不进版本库；compose 使用的端口与相邻项目的容器不冲突
- [x] 已知风险以注释形式固定在代码里：媒体文件对所有知道地址的人永久可取，含未发布与已撤回内容的配图（这是刻意决定，不要"顺手修掉"）

## Comments

实现落点（`./gradlew check` 全套件 226 条全绿，含本工单新增 13 条；需 docker 在跑；nginx 镜像 `nginx:1.27-alpine` 首次需联网拉取）：

- **删除是软删（停用）而非物理删**（`V14__media_soft_delete.sql` 给 `media_asset` 加 `deleted_at`）。行必须保留：`article_revision` / `published_version` 的 `cover_media_id`、`seo_share_image_id` 是指向 `media_asset` 的外键，而文章软删只写 `article.deleted_at`、这些行仍在库里，物理删会撞外键，也让"文章软删后引用不再阻塞删除"无法成立。`findInSite` 与媒体库列表都过滤已删除行，于是工单 08/09 预留的"未停用"语义（草稿警告、提审硬校验、封面降级、正文占位保留）自然生效，不必改那些用例。详见 ADR-0013。
- **引用判定在一条原子语句里**（`MediaAssetJpaRepository.softDeleteIfUnreferenced`）：`update media_asset set deleted_at = … where 站点 + id + deleted_at is null + not exists(…两张内容表…)`。每张内容表 `join article` 并要求 `article.deleted_at is null`：撤回只改线上状态、行仍在 → 引用生效；文章软删 → 整篇排除；历史（superseded）线上版本同样算"内容仍在库里"。引用三形态 = 封面、SEO 分享图（外键列）+ 正文净化 HTML 的 `src="media://<id>"` / `poster="media://<id>"`；末尾引号让 id 精确匹配，不会把 `media://12` 误判成 `media://123`，与 `MarkdownArticleBodyRenderer` 的 src/poster 正则同形。`@Transactional` 落在仓储方法，应用层不握事务、提交后再删文件。影响 0 行时重读一次区分 409 `MEDIA_HAS_REFERENCES` 与 404 `MEDIA_NOT_FOUND`。
- **用例与端点**：`MediaDeletionService.delete`（成员 + `media:delete`，非成员统一 404）→ 读回相对地址 → 原子软删 → `MediaStorage.delete` 删原图与缩略图（音视频无缩略图），业务代码不碰文件系统。`DELETE /api/admin/sites/{siteCode}/media/{mediaId}` 回 204；错误码 `MEDIA_NOT_FOUND`（404）/ `MEDIA_HAS_REFERENCES`（409）/ `FORBIDDEN` 收进 `MediaProblemAdvice`。不存在任何 PUT/PATCH 覆盖式更新接口，也没有媒体读取接口。
- **nginx 直出**：`docker-compose.dev.yml`（`postgres:17` / `redis:7-alpine` / `nginx:1.27-alpine`），宿主机端口 `5433/6380/8081` 刻意避开相邻项目已占用的 `5432/6379`；`application-dev.yml` 的 dev 档连接默认值与之一致（环境变量仍可覆盖）。nginx 与应用共享 `./var/uploads`（应用写、nginx 只读挂 `/uploads`），该目录进 `.gitignore`。`docker/nginx.conf` 用 `autoindex off` + `sendfile on`，字节范围由静态模块原生支持（`max_ranges` 故意不设，设 0 反而禁用）。
- **测试**：`MediaDeletionApiTest`（10 条 HTTP 主接缝）覆盖无引用可删且两文件落地移除、草稿正文/仅线上版本/封面引用禁删、文章软删后引用释放、撤回不解除引用、删除即停用（媒体库不再列出、草稿里 `MEDIA_NOT_FOUND` 警告）、权限与跨站矩阵、无覆盖式更新接口、无媒体读取接口。`NginxServingTest` 真起 `nginx:1.27-alpine` 加载同一份 `docker/nginx.conf`，断言目录路径不返回文件清单、Range 请求回 206 且 `Content-Range` 与字节正确。`DevComposeConfigTest` 钉住三服务镜像、非冲突端口、共享上传目录与 `.gitignore`。
- **刻意保留**：媒体文件对知道地址者永久可取（含未发布/已撤回内容配图）是 ADR-0005 接受的刻意风险，已在 `AdminMediaController`、`PublicMediaUrls` 与 `docker/nginx.conf` 以注释固定，不要"顺手修掉"；软删保留数据库行，媒体库只增不减，本期不做孤儿清理/配额（spec Out of Scope）。

## 评审轮修复

- **前导零占位漏判引用**：写/读路径都用 `Long.parseLong` 解析 `\d+`，因此 `media://012` 与 `media://12` 指向同一份媒体；原字面量 `strpos` 匹配会漏掉前者，导致删除被引用的媒体成功、线上出坏图。改为 PostgreSQL 正则 `~`，模式 `src="media://0*<id>"` / `poster="…"`，`0*` 覆盖前导零、末尾引号仍保证 id 精确；补 `aPlaceholderWithLeadingZerosStillBlocksDeletion` 回归用例。
- **结清 ADR-0011 的未决项**：在 ADR-0013 明确缩略图对外地址 = 前缀 + `thumbnailRelativeAddress`（真实兄弟文件、nginx 无需 rewrite），不改前台契约字段。评审提出的"https 前缀 vs dev http nginx""文件删除尽力而为留孤儿""与 spec §运行时 5432/6379 的字面偏离"均在 ADR-0013 后果段记为刻意取舍，不改动既有规则。
- **变异实验暴露三处未覆盖的引用路径**（第二轮评审）：对 `softDeleteIfUnreferenced` 的每个条件做变异（移除后跑 `MediaDeletionApiTest`），`r.seo_share_image_id`、`p.body_html ~ :posterPattern` 与 published_version 子查询的 `a.deleted_at is null` 三处移除后套件仍全绿——即无测试保护。补 5 条用例：SEO 分享图（Revision）、视频 poster（Revision）、仅线上版本的 poster、线上版本封面+分享图、以及"撤回后再软删整篇"释放线上版本引用；复跑变异矩阵，11 个条件里 10 个被杀死，唯一存活的 `m.deleted_at is null` 只是并发双删时把"两次 204"收敛成"一次 204 / 一次 404"的防御性守卫，没有确定性用例能区分，记为可选。
- **去掉未要求的 nginx `location ~ /\. deny`**、把 `.gitignore` 收窄为 `/var/uploads/`；`DevComposeConfigTest` 改用真实 `git check-ignore` 行为断言，端口冲突改为解析映射后断言宿主机端口。
