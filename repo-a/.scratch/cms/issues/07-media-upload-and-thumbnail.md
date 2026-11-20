# 07: 媒体上传与缩略图

**What to build:** 有 `media:upload` 的人通过后台接口把文件交给系统：文件流式落入本地存储（存储是一个 domain 端口，本期只有本地文件系统实现），图片同步生成 480px JPEG 缩略图，库里记录**相对地址**与元数据；本站所有后台账号共享同一媒体库并可检索复用。删除与 nginx 直出不在本工单（工单 14）。

**Blocked by:** 03 站点配置十二个键与变更留痕

**Status:** ready-for-agent

- [x] 上传接口接收 multipart 文件，成功后返回媒体标识、类型、相对存储地址、原始文件名与缩略图相对地址（音视频无缩略图）
- [x] 落盘路径按站点分目录、文件名一律不可猜、原始文件名只入库不进路径
- [x] 图片以能否被解码为判定：解码失败即拒绝上传，不产生任何文件
- [x] 图片上传成功必然伴随缩略图生成；缩略图生成失败时整个上传失败、已写入的文件不留存
- [x] 白名单为 jpg/png/gif/mp3/wav/mp4；webp 上传被明确拒绝（理由：所选缩略图实现与 JDK 都无法解码 webp）
- [x] mp3/wav/mp4 接受手写文件头签名核验，把文本或 HTML 改扩展名冒充音视频的上传被拒
- [x] 图片上限 10MB、音视频上限 200MB；超限时在传输途中中止且不残留半成品文件
- [x] 上传不落内存全量缓冲：大文件上传期间应用堆内存无对应量级增长（以测试可运行的方式验证，例如限制堆大小后仍能完成一次大文件上传）
- [x] 同一文件重复上传产生两个独立媒体资产（不去重、不做内容哈希）
- [x] 媒体列表可按类型、原始文件名模糊、上传者、时间区间筛选；所有本站后台账号可见全部媒体，只记上传者与时间用于留痕
- [x] 存储端口在测试中由临时目录实现，生产配置指向共享上传目录；接口行为不因实现不同而变化
- [x] 他站成员访问本站媒体接口返回 404

## Comments

实现落点（`./gradlew test` 全套件全绿 + `./gradlew mediaHeapUploadTest` 2 条全绿，需 docker 在跑）：

- **表**（`V8__create_media_asset.sql`）：`media_asset` 只存相对地址（`relative_address` / `thumbnail_relative_address`）与元数据（类型、原始文件名、大小、上传者、时间），带站点与上传者外键、按站点+时间的索引。隔离由仓储层强制：`findPage` 的 `Specification` 永远带 `site_id` 谓词。
- **存储端口**（`domain/media/MediaStorage`）：`write/open/delete` 三个方法，唯一实现 `LocalMediaStorageAdapter`（`infrastructure/media`）。根来自 `cms.media.storage-root`，生产指向与 nginx 共享的上传目录，测试用 `@DynamicPropertySource` 覆盖成临时目录——同一适配器、同一条 HTTP 路径，不为媒体另开接缝。`write` 用 8KB 固定缓冲边读边计数，超限在写入溢出块前中止并删半成品，永不物化整个 `byte[]`；I/O 失败翻成 `STORAGE_ERROR`。
- **流水线**（`MediaUploadService`）：`requireUploader`（成员 + `media:upload`）→ 白名单/扩展名 → 流式写原文件 → 图片解码生成 480px JPEG 缩略图 / 音视频核文件头 → 插库；任一失败删掉已写入的两个文件。写文件在数据库事务之外，插库自带事务。原始文件名只入库不进路径，地址由 `MediaAddressFactory` 按 `{siteCode}/{yyyyMM}/{uuid}.{ext}` 生成（每次新 UUID，重复上传即独立资产）。
- **图片**：`ImageIoThumbnailGenerator` 用 JDK ImageIO 解码即校验（读不出/损坏即 `DECODE_FAILED`，webp 无 reader）、等比缩到长边 ≤480、白底合成、统一 JPEG；gif 取静帧。纯 JDK、零新依赖（详见 ADR-0011 为何没用规格提到的 Thumbnailator）。
- **音视频**：`MediaType` 自带手写文件头签名（WAV `RIFF`/`WAVE`、MP3 `ID3`/帧同步、MP4 `ftyp`），文本/HTML 改扩展名一律 `SIGNATURE_MISMATCH`。
- **配置**：`application.yml` 的 `spring.servlet.multipart`（`max-file-size/max-request-size=256MB` 高于应用内 200MB 上限、`file-size-threshold=0B` 让 part 直接落容器临时文件）与 `cms.media.*`（10MB / 200MB / 480 / 存储根）。大小与缩略图尺寸是运维参数，不进十二个站点配置键。
- **HTTP**：`POST/GET /api/admin/sites/{siteCode}/media`。上传 201，返回 `id / type / category / originalFilename / relativeAddress / thumbnailRelativeAddress / sizeBytes / uploaderId / uploaderUsername / uploadedAt`；音视频 `thumbnailRelativeAddress` 为 null。列表走统一分页信封 `{items,total,page,size,totalPages}`，支持 `type`（格式或 IMAGE/AUDIO/VIDEO）、`q`（原始文件名模糊）、`uploaderId`、`createdFrom/createdTo`（ISO-8601 瞬时）。列表读只要求"是本站成员"——种子里 ADMIN 没有 `media:readAny` 却必须能看见共享库，故沿用标签词表读的 `requireMembership` 先例；非成员与不存在站点统一 404。
- **错误码**：`INVALID_MEDIA_REQUEST`（字段级 errors）、`MEDIA_TYPE_NOT_ALLOWED`（带 `reason`：webp 为 `WEBP_NOT_DECODABLE`）、`MEDIA_DECODE_FAILED`、`MEDIA_THUMBNAIL_FAILED`、`MEDIA_SIGNATURE_MISMATCH`、`MEDIA_TOO_LARGE`（413）、`MEDIA_STORAGE_ERROR`；容器的 `MaxUploadSizeExceededException` 也收进 `MEDIA_TOO_LARGE`。
- **测试**：`MediaApiTest` 18 条 HTTP 主接缝覆盖全部十二条验收（上传字段与落盘地址、Unguessable 文件名按站点隔离、三类图片真图 fixture 生成 480px JPEG、解码失败/签名失败回滚后无文件、webp 与白名单、伪装音视频、11MB 图片超限中止、16MB wav 完整落盘、重复上传独立资产、列表四类筛选与时间区间、全站共享与权限矩阵、分页与非法参数、跨站 404）。`MediaHeapUploadTest` 在 320m 堆里流式上传 192MB wav 成功、201MB 被 413 中止且无半成品，正是验收项 8 的"限制堆大小"验证；堆约束由独立 Gradle 任务 `mediaHeapUploadTest`（`check`/`build` 带起）承担，该用例同时也属于常规 `test` 任务，`./gradlew test --tests <ClassName>` 仍可用。

关键决策记录在 `docs/adr/0011-media-upload-storage-and-thumbnail.md`：存储端口形状与临时目录覆盖、落盘顺序与回滚、流式设计的约束与堆验证、纯 JDK ImageIO 而非新依赖、缩略图是独立真实文件（规格的 `{相对地址}/thumbnail` 是 URL 形式，物理上不能当路径）、运维参数不进 SiteConfig、列表按成员而非 `media:readAny` 放行、重复上传即新资产。

刻意保留（不是遗漏）：nginx 直出、删除保护、对外 URL 拼接（含 `media://` 占位替换与前缀缺失 WARN）属于工单 10/12/14；本工单只把文件、库内相对地址与检索端口立住，使缩略图、签名、流式上限在本工单即可验收。媒体文件被知道地址者永久可取是 ADR-0005 接受的刻意风险，不要在后续工单"顺手修掉"。
