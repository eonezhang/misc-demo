# 标签归一化的形状与"引用"的归属

工单 06 交付标签词表治理。规格写清了业务规则（开放词表、去首尾空白 + 大小写不敏感、
归一化结果站点内唯一、改名即时可见、合并转移引用并停用源、有引用禁止物理删除、
每篇标签上限读自站点配置），但没有写清"引用"存在哪里、文章聚合尚不存在（工单 08）时
合并与删除保护如何落地、以及默认上限由谁回落。这里记录本轮的选择。

## 决策

- **名字只存标签一处，引用按 tag id 存放。** `site_tag` 存 `name` 与 `normalized_name`，
  `article_tag(site_id, article_id, tag_id)` 是"某篇文章引用某个标签"的关联。
  文章读自己的标签时按 id 回查，因此 rename 只改 `site_tag.name` 一行，所有引用下一次读取
  立即看到新名字，不需要广播更新，也不存在名字的冗余副本。这与规格"领域不变式由领域对象持有"
  一致：即时可见性是引用方式的必然后果，不是一段同步逻辑。
- **归一化 = `strip()` + `toLowerCase(Locale.ROOT)`，不做同义词与繁简折叠。** 用 `strip()`
  而不是 `trim()`（Unicode 空白）、`Locale.ROOT` 而不是默认 locale（避免土耳其语 I 等本地化漂移）。
  归一化结果落在 `normalized_name` 列，由 `unique (site_id, normalized_name)` 裁定站点内唯一；
  显示名保留首次创建时的大小写与内部空白，仅去掉首尾空白。`normalized_name` 列宽放到 120，
  是因为小写折叠可能让码点数变多（`İ` → `i̇`），不能被 30 的名字列宽反过来截断。
- **`article_tag` 关联表由词表工单建立，但 article_id 的外键留给工单 08。** 规格说"挂到 Article 上
  由工单 08 完成"，指的是 Article 聚合与挂标签的写路径；而"引用"这个概念必须先有落点，
  否则合并转移引用、删除保护、以及"引用即时可见"都无法在本工单验收。故本工单建表并让
  `TagRepository` 独占它的读写（`transferReferences` / `referenceCount(s)` / `deleteIfUnreferenced`），
  工单 08 复用这张表、再补 `article_id → article(id)` 外键，不另建第二套关联。
  关联表带 `site_id` 外键、查询一律带站点谓词，遵守 ADR-0001 的隔离要求。
- **合并 = 转移引用 + 停用源，在同一事务里完成。** 先把 source 的每条引用按 article_id
  `insert ... on conflict (site_id, article_id, tag_id) do nothing` 复制到 target（同文章已引用
  target 时去重），再删掉 source 的引用，最后用条件更新把 source 的 `enabled` 翻为 false、
  版本 +1。`expectedVersion` 守卫 source；条件更新落 0 行即 409，事务回滚会一并撤销引用转移。
  target 自身的字段不变、版本不推进——引用不属于标签自身的版本化状态。两个不变式在应用层
  守住：源不能是目标自己（否则删源引用会把引用清空），目标必须是启用标签（否则等于把引用
  转进停用标签，绕过"停用不可再被引用"）。
- **物理删除由"无引用"这一个条件在一条 DELETE 里裁定。** 删除不是"更新"，不携带
  `expectedVersion`（与工单 05 的 `ColumnAdministration.delete` 一致；§API 契约只对更新要求
  请求体带版本号）。先给出友好的 409 `TAG_HAS_REFERENCES`，最终以
  `delete ... where not exists (引用)` 兜住并发新增引用：影响 0 行再读一次，区分是刚被新增
  引用还是标签已被并发删除。停用标签的名字仍被占用，resolve-or-create 命中它时回 409
  `TAG_DEACTIVATED` 而不是复活或另建第二个，落实"停用标签不可再被新引用选中"。
- **resolve-or-create 用 `insert ... on conflict do nothing`，不靠先查再写、也不把约束冲突变 500。**
  并发下两个同名词表只有一个插入，落败方再读一次拿到既有实体（回 200），新建方回 201。
  改名撞到另一个标签已有的归一化名走条件更新的唯一约束冲突，回 409 `TAG_NAME_CONFLICT`。
- **鉴权沿用站点成员关系 + Permission 判定。** 读要求本站成员；创造要求 `tag:attach`（EDITOR 的种子里有，
  ADMIN 没有），改名/合并/停用/删除分别要求 `tag:rename`/`tag:merge`/`tag:deactivate`/`tag:delete`。
  非成员与不存在站点统一 404（SITE_NOT_FOUND），权限不足 403。判定只看 Permission。
- **每篇标签上限的有效值由消费方回落，不在建站时物化（承接 ADR-0008）。** `maxTagsPerArticle`
  仍是站点配置键，5–10 的合法性由 `SiteConfigKey` 在写入时校验；未配置时由消费者
  `TagAdministration.vocabulary` 直接回落到默认 10，不为此建静态工具类（AGENTS.md 禁止把领域
  行为放进静态工具，也不为尚无消费者的工单 08 预留抽象）。本工单把它作为词表读模型的一个字段
  输出，使"读自站点配置、默认 10、越界被拒"可在 HTTP 接缝上验收；工单 08 的文章写路径届时
  自行读取该配置并判上限，不在这里提前实现挂标签逻辑。

## Considered Options

- 把引用记成标签上的一个计数（被否：合并要去重、要按文章转移，计数无法表达"同一文章同时引用
  源与目标"的情形）。
- 把 article_tag 表整个推迟到工单 08（被否：本工单"合并转移引用""有引用禁止删除""改名即时可见"
  将全部无法验收，等于把词表治理留成空壳；工单 05 已示范"文章尚未存在"时的处理边界，
  但本工单的验收项都围绕引用展开，不能一并推迟）。
- 用数据库函数索引 `lower(name)` 表达唯一（被否：Postgres 的 `lower` 受 locale 影响，会与
  Java 侧 `Locale.ROOT` 的归一化规则产生两份真相；存一列显式归一化名更可控）。
- 给 SUPER_ADMIN 在站内标签端点开旁路（被否：ADR-0004，平台超管在站点之外）。

## Consequences

- 工单 08 必须复用 `article_tag` 表与 `TagRepository` 的引用端口，并为 `article_id` 补外键；
  不要另建关联表或改用"把标签名冗余进文章"的写法，否则改名即时可见这条不变式会失效。
- 工单 08 的 attach 写路径要检查标签 `enabled`，并读取 `maxTagsPerArticle` 的有效值（默认 10）判上限；
  停用标签在本工单已由 resolve-or-create 与合并目标校验挡住，写路径不应绕过它。
- 工单 12 引入配置缓存时，标签词表响应的 `maxTagsPerArticle` 也要随配置写失效；当前读路径
  收敛在 `TagAdministration.vocabulary`，失效点只有这一处。
- 改名到与另一标签同归一化名、以及并发创建同名标签，分别由 `TAG_NAME_CONFLICT` 与
  resolve-or-create 的复用语义处理，前端按 code 本地化即可。
