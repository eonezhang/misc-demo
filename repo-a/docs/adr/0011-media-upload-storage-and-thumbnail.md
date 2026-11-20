# 媒体上传：存储端口、流式落盘与缩略图的形状

工单 07 交付媒体上传、缩略图、媒体库检索。规格写清了大部分业务规则（相对地址入库、
按站点分目录 + UUID 文件名、图片解码判定、缩略图必成、音视频文件头核验、大小上限、
全站共享、跨站 404），但有几处落地形状没有定死：缩略图相对地址到底指什么、
"不落内存全量缓冲"如何验证、缩略图用哪个实现、列表读按哪个权限放行。这里记录本轮选择。

## 决策

- **存储是 domain 端口，本期唯一实现是本地文件系统。** `MediaStorage` 只有 `write/open/delete`
  三个方法：写入流式、读回供解码/核验、删除供回滚与工单 14。根来自 `cms.media.storage-root`
  （生产指向与 nginx 共享的上传目录），测试用 `@DynamicPropertySource` 覆盖成临时目录——
  **同一个适配器、同一条 HTTP 路径**，不为媒体另开接缝（spec §接缝）。原始文件名只入库，
  从不进端口或路径；落盘名一律 `{siteCode}/{yyyyMM}/{uuid}.{ext}`。

- **落盘顺序与回滚。** 先流式写原文件 → 生成缩略图 / 核验文件头 → 插库；
  任一环节（解码失败、缩略图失败、签名不符、入库失败）都删掉已写入的两个文件，绝不留半成品。
  写文件在数据库事务之外，`repository.save` 自带事务，不持有连接等待文件 I/O。
  入库失败尽力回滚，删除失败只留孤儿文件 + ERROR 日志（规格明确本期不做孤儿清理）。

- **流式是设计约束，不是测试里量出来的数。** `write` 用固定 8KB 缓冲边读边计数，
  超限（`>` 上限）在写入溢出块之前中止并删半成品，永不调用 `getBytes()` 或物化整个 `byte[]`。
  Servlet 侧 `file-size-threshold=0B` 让 multipart 直接落容器临时文件，
  `max-file-size/max-request-size=256MB` 高于应用内 200MB 上限，容器不会先拒。
  验证方式是 acceptance 明确要求的"限制堆大小后仍能完成一次大文件上传"：
  单独一个 `mediaHeapUploadTest` 任务用 320m 堆跑一次 192MB 流式上传（客户端也流式生成、
  不落测试堆），全量读进内存的实现会 OOM，只有流式能回 201；同任务再验 201MB 被 413 中止。
  把堆约束放在独立任务，是为了不把它施加给整个套件（`startAnotherApplication` 会短暂起两个上下文）。

- **缩略图用 JDK ImageIO；webp 由 `org.sejda.imageio:webp-imageio` 补齐解码/编码。** 规格 §运行时把 Thumbnailator 列为"唯一新增的第三方
  功能依赖"，但工单 07 的验收全是行为（能否解码、480px JPEG、失败即拒），没有库约束。
  `ImageIO.read` 解码即校验（读不出图/损坏即 `DECODE_FAILED`），
  `Graphics2D` 等比缩到长边 ≤480（与 Thumbnailator `.size` 一样只缩不放）、白底合成透明、
  `ImageIO.write(..., "jpg", ...)` 统一 JPEG；gif 取静帧。JDK 不含 webp reader，因此新增唯一的图片编解码依赖
  `webp-imageio`（版本 0.1.6，经 `gradle/libs.versions.toml` 管理）；webp 与其他图片格式走同一条解码判定与缩略图路径。
  若将来换实现，只需替换 `ThumbnailGenerator` 的适配器，端口与流水线不变。

- **缩略图相对地址是一份独立的真实文件，不是 `{媒体相对地址}/thumbnail`。** 规格 §媒体与存储
  写"缩略图为 `{媒体相对地址}/thumbnail` 形式由同一前缀拼出"，但原图相对地址指向一个**普通文件**，
  在其路径后追加 `/thumbnail` 在普通文件系统上物理冲突（同一路径不能既是文件又是目录）。
  因此缩略图落在同 uuid 的兄弟文件 `{uuid}-thumb.jpg`，`thumbnail_relative_address` 存这份真实
  文件的相对地址，测试可直接解析到文件并断言它是 480px JPEG。完整对外 URL 的拼接
  （含媒体访问前缀、`/thumbnail` 之类的 nginx rewrite）属于工单 10/12/14 的读取与直出，本工单不实现。
  上传与列表都返回 `relativeAddress` 与 `thumbnailRelativeAddress`（音视频为 null）。

- **音视频文件头签名是 `MediaType` 自己的行为。** WAV `RIFF`/`WAVE`、MP3 `ID3` 或帧同步、
  MP4 `ftyp`，手写、无新库，文本/HTML 改扩展名一律 `SIGNATURE_MISMATCH`。图片不靠签名而靠解码判定。

- **大小上限、缩略图长边是运维参数，进 application.yml 不进 SiteConfig。** 承接规格的切分线
  （"读者或编辑能感知的才进站点配置"）：`cms.media.max-image-size=10MB`、
  `max-audio-video-size=200MB`、`thumbnail-long-edge=480` 由 `MediaProperties` 承载。

- **列表读只要求"是本站成员"，不按 `media:readAny` 放行。** 验收要求"所有本站后台账号可见全部媒体"，
  而种子映射里 ADMIN 只有 `media:delete`/`media:upload`、没有 `media:readAny`（V5）。
  若按该权限点把关，ADMIN 反而看不见自己站的媒体库。沿用标签词表读的先例：
  `requireMembership` 只查成员关系，非成员统一 404；`uploaderId` 只作留痕筛选、不是可见性边界。
  上传仍要求 `media:upload`（AUDITOR 403）。`type` 筛选同时接受格式名（jpg/png/…）与类别
  （IMAGE/AUDIO/VIDEO），响应同时给 `type`（格式）与 `category`（类别）。

- **重复上传即新资产。** 每次 `MediaAddressFactory` 生成新 UUID，不做内容哈希、不去重。

## 后果

- 媒体文件对所有知道地址的人永久可取（含未发布/已撤回内容），这是 ADR-0005 接受的刻意风险，
  不要在后续工单"顺手修掉"。
- 缩略图地址形状与规格里的 URL 形式不同；工单 14 做 nginx 直出时需要按这里的真实文件名
  配置 rewrite 或决定对外 URL 形式，库内相对地址保持本工单的形状不变。
- `mediaHeapUploadTest` 是独立任务（320m 堆），`check`/`build` 会带起；`MediaHeapUploadTest`
  同时也属于常规 `test` 任务（默认堆），所以 `./gradlew test --tests <ClassName>` 依旧可用。
  真正"限制堆大小"的那次运行由独立任务承担，不把堆约束施加给整个套件。
