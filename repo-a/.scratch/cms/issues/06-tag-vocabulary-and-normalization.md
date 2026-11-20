# 06: 标签词表与归一化

**What to build:** 站点有一份**开放**的 `Tag` 词表：EDITOR 在挂标签时可直接创造新标签，而系统靠归一化保证 `Travel`、`travel`、` TRAVEL ` 是同一个标签；站点 `ADMIN` 拥有改名、合并、停用与删除的收拾能力。本工单交付词表本身的治理，挂到 `Article` 上由工单 08 完成。

**Blocked by:** 02 建站点与站点开关, 03 站点配置十二个键与变更留痕

**Status:** ready-for-agent

- [x] 标签名 1–30 字符；归一化规则为去首尾空白 + 大小写不敏感，归一化结果在站点内唯一
- [x] 用已存在（含仅大小写或空白差异）的名字创建标签时返回既有标签，而非新建第二个
- [x] 归一化不做同义词与繁简处理，测试断言"繁体与简体视为两个标签"
- [x] 重命名标签后，所有引用该标签的文章在下一次读取时立即看到新名字
- [x] 合并标签把源标签的全部引用转到目标标签并停用源标签；停用标签不再可被新引用选中
- [x] 存在引用的标签禁止物理删除，只能停用；无引用时允许删除
- [x] 改名、合并、停用、删除均需 `tag:rename`/`tag:merge`/`tag:deactivate`/`tag:delete`，EDITOR 尝试时 403（他站则 404）
- [x] 标签更新携带 `expectedVersion`，冲突返回 409
- [x] 每篇标签上限的可配置性在本工单可验证（读自站点配置，默认 10，允许 5–10），越界配置被拒

## Comments

实现落点（`TagApiTest` 17 条 HTTP 主接缝 + `TagTest` 8 条领域接缝全绿，需 docker 在跑）：

- **表**（`V7__create_site_tag.sql`）：`site_tag`（`name` / `normalized_name` 站点内唯一、启停、乐观锁 `version`）与 `article_tag`（`site_id, article_id, tag_id`，`unique(site_id, article_id, tag_id)`）。名字只存标签一处、引用按 tag id 存放，所以改名即时可见。`article_id` 外键留给工单 08 建 `article` 表后补——本工单没有文章聚合，关联由测试经 jdbc 写入、后续写路径经 `TagRepository` 端口写入，不建悬空文章实体。
- **领域**（`domain/tag/`）：`Tag` 聚合根用 `strip()` + `toLowerCase(Locale.ROOT)` 归一化（不折叠繁简）、1–30 码点、`rename`/`disable`/`requireVersion` 三种有名字的行为；`TagRepository` 端口独占引用读写。每篇标签上限的默认有效值由消费者 `TagAdministration.vocabulary` 直接回落（承接 ADR-0008，不为静态工具类或未来工单预留抽象）。
- **并发与治理**：resolve-or-create 用 `insert ... on conflict do nothing`（并发同名只有一个新建、落败方复用回 200）；改名撞名回 409 `TAG_NAME_CONFLICT`；合并 = `insert ... on conflict ... do nothing` 按文章去重转移引用 + 删源引用 + 条件更新停用源，同一事务，版本冲突回滚一并撤销，且在应用层守住"源不能是目标自己""目标必须启用"两个不变式；物理删除由"无引用"单条 DELETE 裁定（删除不是更新，不带 `expectedVersion`，与工单 05 的栏目删除一致），停用名字仍占用、被选中回 409 `TAG_DEACTIVATED`。`expectedVersion` 覆盖改名/合并/停用三种更新，409 带 `currentVersion` 与 `lastModifiedBy`（用户名）。
- **HTTP**：`POST/GET /api/admin/sites/{code}/tags`、`PUT .../tags/{id}`（改名）、`POST .../tags/{id}/merge`、`POST .../tags/{id}/deactivate`、`DELETE .../tags/{id}`。创造要求 `tag:attach`（种子里 EDITOR 有、ADMIN 无），四个治理动作各要对应 Permission；非成员与不存在站点统一 404（SITE_NOT_FOUND），权限不足 403。`GET /tags` 返回含停用标签的词表、每项 `referenceCount` 与 `maxTagsPerArticle`（读自站点配置，未配置回落 10）。
- **错误码**：`INVALID_TAG_REQUEST`（字段级 `errors`）、`TAG_NOT_FOUND`、`TAG_NAME_CONFLICT`、`TAG_VERSION_CONFLICT`、`TAG_HAS_REFERENCES`、`TAG_DEACTIVATED`。
- **测试**：HTTP 接缝用 `article_tag` 的 jdbc 插入模拟"文章引用"，断言合并后引用数从 2/2 变成 0/3（去重）、改名后引用数不变而名字更新、停用不清空已有引用、自合并/合并进停用标签被拒、有引用禁止删除、缺失 `expectedVersion` 400、权限矩阵、跨站 404、改名/停用/合并的版本 409、上限默认/配置/越界。领域接缝钉住归一化、繁简不合并、名称边界、版本推进。

关键决策记录在 `docs/adr/0010-tag-normalization-and-reference-model.md`：名字一处 + 引用按 id、归一化用 `strip()`/`Locale.ROOT`、`article_tag` 由词表工单建立但外键留给 08、合并与删除的单事务/单语句裁定、resolve-or-create 用库裁定并发、上限有效值由消费方回落。

刻意保留（不是遗漏）：文章侧的端到端"引用改名/停用影响"由工单 08 在 `Article` 聚合上补齐（与工单 05 把文章相关不变式留给工单 10 同一手法）；本工单把"引用"这一概念、关联表与词表治理端口先立住，使合并/删除保护/即时可见在本工单即可验收。ADMIN 种子不含 `tag:attach`，因此创造标签由 EDITOR 完成，治理由 ADMIN 完成——判定只看 Permission，映射可编辑（工单 04）。
