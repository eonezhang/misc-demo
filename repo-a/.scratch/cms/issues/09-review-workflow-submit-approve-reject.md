# 09: 审核流程 — 提审、队列、认可与打回

**What to build:** EDITOR 把活动 `Revision` 提交进本站审核队列，AUDITOR 在队列里同时看到当前 PublishedVersion（若存在）、待审 Revision 和结构化差异，认可或打回。打回必须写理由，作者改后回到草稿重新提审。每一次审核都留下只增不改的 `ReviewRecord`。审核通过即获得立即或预约生效资格；线上更新在工单 10/11 完成替换。

**Blocked by:** 08 文章草稿与两份状态 + 写路径渲染

**Status:** ready-for-agent

- [x] 提审需 `article:submit`；提审成功后 `ReviewState` 为待审，该 Revision 锁定不可再编辑
- [x] 提审时硬校验：正文引用的媒体必须存在、属于本站且未停用；`Column` 必须已指定；标签数不超上限。任一不满足则提审被拒并逐项说明
- [x] 撤回提交需 `article:withdrawSubmission`，只作用于待审内容，撤回后回到草稿并可继续编辑
- [x] 审核队列接口列出本站待审内容，默认按提交时间倒序，排序字段走白名单
- [x] 审核队列项与送审详情返回待审 Revision 的完整正文与媒体呈现效果；若文章已有 PublishedVersion，同时返回当前线上内容、发布场景和结构化差异；此读取不计入 `ViewCount`
- [x] 认可需 `article:approve`、打回需 `article:reject`，EDITOR 无这两项权限时调用被拒
- [x] **同一账号既提交又审核自己那份内容时被硬拒**，错误信息指向自审自批禁令；即便映射被编辑为 EDITOR 持有 approve，该不变式仍然生效
- [x] 打回必须写理由，打回后 `ReviewState` 为被打回，作者编辑后回到草稿
- [x] 每份内容可查其全部 `ReviewRecord`：审核人、时间、结论、理由、提交说明；只增不改，无更新与删除接口
- [x] 两人同时审核同一份内容时后者返回 409，并被告知该内容的版本已因他人审核而前进
- [x] ADMIN 不持有 approve/reject（种子映射），他站成员一律 404


## Comments

工单 16 和 ADR-0015 将本工单的审核对象明确为不可变 Revision：已发布文章更新时，审核队列同时显示旧 PublishedVersion、待审 Revision、发布场景和即时结构化差异。`ReviewRecord` 关联 Revision ID 与审核时版本，并增加 `publicationType`；差异文本不复制进留痕。

- **表**（`V10__article_submission_and_review_record.sql`）：`article_revision` 增加 `submitted_at` / `submitted_by` / `submission_note`，并建 `(site_id, review_state, submitted_at desc, id desc)` 索引；`review_record` 存站点、文章、Revision、审核人、结论（APPROVE/REJECT）、理由、**提交说明快照**与时间。提交说明做快照而不是联查，因为 Revision 上的下一次提交会覆盖它。
- **版本**：审核类动作（提审/撤回/认可/打回）让 `Article` 与 `Revision` 的版本一起前进，前端只需要一个 `expectedVersion`。条件更新同时覆盖两行；后到者影响 0 行即 409 `ARTICLE_VERSION_CONFLICT`，带 `currentVersion` 与 `lastModifiedBy`（两人同时审核的后者因此被告知版本已因他人审核前进）。
- **提审硬校验**（`SubmissionReadinessValidator`）：栏目已指定、正文 HTML 的 `src/poster` 引用的媒体全部存在且属于本站、标签数不超上限；三项一次以 `problems[]` 返回（`ARTICLE_SUBMISSION_REJECTED`, 400），文本里提到 `media://` 不算引用。校验在状态与版本判定之后执行，所以重复提审始终是 409 而不是被说成 400。媒体本期没有"停用"状态（删除保护在工单 14），"未停用"暂时等价于存在。
- **端点**：`POST /articles/{id}/submission`（提审）、`POST /articles/{id}/submission/withdrawal`（撤回提交）、`POST|GET /articles/{id}/reviews`（认可/打回、留痕）、`GET /review-queue`。队列默认 `IN_REVIEW`、`-submittedAt`，排序白名单 `submittedAt/updatedAt/createdAt/title` 支持 `-` 前缀，非法值 400 `INVALID_REVIEW_QUEUE_QUERY`。队列项与文章详情返回同一份冻结的 Markdown + HTML；后台读不经过前台计数（`ViewCount` 在工单 10 才出现，本工单没有可计数的读路径）。
- **授权与不变式**：提审/撤回要求 `article:submit` / `article:withdrawSubmission` 且必须是作者本人；队列要求 `article:readAny`；认可/打回要求 `article:approve` / `article:reject`；留痕读取要求 `reviewRecord:read`。非本站成员统一 404。自审自批禁令放在 `Article.requireIndependentReviewer`（提交者或作者本人即拒），因此即使把 `article:approve` 编辑进 EDITOR 映射也仍然 403 `SELF_REVIEW_FORBIDDEN`；测试覆盖了这条扩权路径。
- **打回**：理由必填（去首尾空白；规格未设长度上限，因此不发明一个），`REVIEW_STATE_CONFLICT` 409 表示内容不在待审；打回后作者编辑即回到 DRAFT（沿用工单 08 的 `Revision.revise`）。审核留痕只提供 POST 与 GET，PUT/DELETE 落到 405。
- **不在本工单**：认可后的线上可见性与 `ViewCount`（工单 10）、预约发布（工单 11）、撤回文章的理由与预约作废留痕（工单 10/11 会扩展 `review_record.conclusion` 的取值）。
