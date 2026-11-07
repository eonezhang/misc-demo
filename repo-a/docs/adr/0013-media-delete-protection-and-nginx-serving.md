# 媒体删除保护与 nginx 直出：软删、引用判定与共享目录

工单 14 把媒体生命周期的两端补齐：引用即禁删，以及文件由 nginx 直出。规格（spec §媒体与存储、
ADR-0005）写清了"被任何 Revision 或 PublishedVersion 引用即禁止删除"与"应用不提供媒体读取接口"，
但没定死"删除是物理删还是软删""引用怎么在库里判定""dev compose 怎么和相邻项目错开"。这里记录本轮选择。

## 决策

- **删除是软删（停用），不是物理删除。** `media_asset` 加 `deleted_at`，删除只写这一列；`findInSite`
  与媒体库列表都过滤已删除行，于是删除后的媒体对前台地址拼装、封面降级、草稿警告、提审硬校验
  全部等同于"不存在/已停用"——工单 08/09 注释里预留的"未停用"语义由此自然生效，不必改那些用例。
  行必须保留：`article_revision` / `published_version` 的 `cover_media_id`、`seo_share_image_id` 是
  指向 `media_asset` 的外键，而文章软删只写 `article.deleted_at`、这些 Revision/PublishedVersion
  行仍在库里；物理删除会撞外键，也会让"文章软删后其引用不再阻塞删除"无法成立。真正被移除的是
  文件：删除成功后经 `MediaStorage.delete` 移除原图与缩略图，业务代码不碰文件系统。

- **"引用"覆盖三种形态，且排除已软删文章。** 引用 = 封面、SEO 分享图（外键列），以及正文净化 HTML
  里的 `src="media://<id>"` / `poster="media://<id>"` 占位。判定放在一条 `update ... where not exists`
  原子语句里（与工单 06 `deleteIfUnreferenced` 同一手法）：两张内容表各一个 `not exists`，`join article`
  并要求 `article.deleted_at is null`。撤回只改 `publication_state`、行仍在，引用照旧生效；历史
  （superseded）线上版本同样是"内容仍在库里"，一并计入；文章软删后整篇被排除。占位用正则而非
  字面量：写/读路径都用 `Long.parseLong` 解析 `\d+`，故 `media://012` 与 `media://12` 同指一份媒体，
  模式的 `0*` 覆盖前导零、末尾引号保证 id 精确（`media://12` 不会误判成 `media://123`），与
  `MarkdownArticleBodyRenderer` 的 src/poster 正则同形；正文里出现 `media://` 字面量不算引用。

- **并发由语句本身裁定。** 检查与软删在同一条语句完成，`@Transactional` 落在仓储方法上自带事务，
  应用层 `MediaDeletionService` 不握事务、文件删除在提交之后。影响 0 行时重读一次区分"仍有引用"
  （409 `MEDIA_HAS_REFERENCES`）与"已被并发删除"（404 `MEDIA_NOT_FOUND`），不会把外键冲突漏成 500。

- **文件一经写入不可就地替换。** 不新增任何 PUT/PATCH/覆盖式更新接口；`MediaAddressFactory` 每次
  生成新 UUID，因此重复上传即独立资产、永不覆盖既有相对地址。删除之外应用不提供任何媒体读取接口，
  完整对外地址恒为 `mediaAccessPrefix + "/" + relativeAddress`，由 nginx 服务。

- **结清 ADR-0011 留下的缩略图 URL 形态。** ADR-0011 把"缩略图对外 URL 怎么拼"留给 10/12/14，
  并指出库内缩略图是同 uuid 的独立真实文件 `{uuid}-thumb.jpg`、不是 `{相对地址}/thumbnail`。本工单
  定：缩略图完整地址 = `mediaAccessPrefix + "/" + thumbnailRelativeAddress`，nginx 以 `/uploads` 为根
  直接命中该真实文件，**不需要任何 rewrite**；后台上传与列表已返回 `thumbnailRelativeAddress`，消费方
  自行拼接即可。spec §API 契约把前台字段固定为原图 `coverMediaUrl`（工单 10/12 的形状），本工单不改
  契约、不新增字段——"列表与首页用缩略图"若要做属于单独改动，不在本工单验收内。

- **dev compose 端口刻意错开相邻项目（与 spec §运行时 5432/6379 的字面值有意偏离）。** 宿主机
  5432/6379 已被相邻脚手架容器占用，而工单 14 验收明确要求"端口与相邻项目容器不冲突"，故映射到
  5433/6380/8081；`application-dev.yml` 的 dev 档连接默认值与之一致（环境变量仍可覆盖），默认档
  `application.yml` 完全不动。nginx 与应用共享 `./var/uploads`（应用写、nginx 只读挂 `/uploads`），
  该目录进 `.gitignore`。nginx 配置 `autoindex off`、`sendfile on`，字节范围由静态模块原生支持
  （`max_ranges` 故意不设，设 0 反而禁用）。

## 后果

- 媒体文件对所有知道地址的人永久可取（含未发布与已撤回内容的配图），这是 ADR-0005 接受的刻意
  风险，已在 `AdminMediaController`、`PublicMediaUrls` 与 `docker/nginx.conf` 以注释固定，不要"顺手修掉"。
- 软删保留数据库行，媒体库只增不减（本期不做孤儿清理、不做配额，见 spec Out of Scope）；存储成本
  的净回收来自文件被移除，不是行被删。`MediaStorage.delete` 按 ADR-0011 是尽力而为：I/O 失败只留
  孤儿文件 + ERROR 日志、接口仍回 204，而行已隐藏、删除无法重试——这是本期接受的运维缺口，
  孤儿文件由人工处理，不在本工单引入重试或补偿。
- `mediaAccessPrefix` 必须是 https URL（`SiteConfigKey`），而 dev nginx 只提供 http :8081；真实部署
  需把前缀指向前置在 nginx 之前的 TLS 终止代理 / CDN，本地冒烟测试可直接打 http 源验证直出。
  这是既有配置规则与 dev 便利之间的刻意取舍，本工单不改 https 校验。
- 引用判定依赖净化 HTML 的属性形状；若将来改净化白名单或媒体占位语法，必须同步核对
  `MediaAssetJpaRepository.softDeleteIfUnreferenced` 里的 `srcPattern` / `posterPattern`，并跑全库
  重渲染任务（ADR-0003）。
