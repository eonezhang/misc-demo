# 05: 栏目树与公开导航

**What to build:** 站点 `ADMIN` 维护一棵最多两层的 `Column` 树（名称、栏目标识、排序、启用），站点前台匿名读取时得到**由栏目直接生成**的导航树——系统里没有独立的菜单实体。

**Blocked by:** 02 建站点与站点开关

**Status:** ready-for-agent

- [x] 创建与编辑栏目需 `column:manage`；EDITOR 与 AUDITOR 只读
- [x] 栏目标识在站点内唯一，跨站点可重复
- [x] 栏目名 ≤50 字符；层级超过两层时创建被拒并说明原因
- [x] 子栏目的父栏目被停用时，子栏目不出现在导航响应中
- [x] 停用栏目不影响其下文章的可访问性这一条本工单先立为不变式测试（文章尚未存在时用状态字段断言，实际端到端断言由工单 10 补齐）
- [x] 删除栏目前允许物理删除的条件是它下面没有任何文章（有上线文章时禁止删除、只能停用的规则由工单 10 验收）
- [x] 导航接口只返回启用栏目并按排序给出，停用的栏目对前台不可见
- [x] 栏目更新携带 `expectedVersion`，冲突返回 409 并带对方版本与最后修改人
- [x] 他站成员访问本站栏目接口返回 404

## Comments

实现落点（全套件 122 条测试全绿，`./gradlew test` 约 2.5 分钟，需 docker 在跑）：

- 表 `site_column`（V6）：站点内 `column_code` 唯一约束、自引用 `parent_id`、乐观锁 `version`。栏目标识格式经确认复用文章 slug 规则（4–80、`^[a-z0-9]+(?:-[a-z0-9]+)*$`）。
- 领域：`Column` 聚合根（两层深度在创建时裁定，不支持改挂父栏目）、`ColumnTree.of(...).navigation()` 承载"只留启用栏目、停用父栏目的子树整体消失"的导航投影与排序规则。
- 后台端点：`POST/GET /api/admin/sites/{code}/columns`、`PUT/DELETE .../columns/{id}`；公开端点：`GET /api/public/sites/{code}/navigation`。鉴权沿用工单 03 模式：非本站成员 404（SITE_NOT_FOUND），角色缺 `column:manage` 403。
- 删除语义经确认：仍有子栏目时物理删除被拒（409 COLUMN_HAS_CHILDREN）；"下面没有任何文章"的条件因文章聚合尚未存在（工单 08）暂无判据，`ColumnAdministration.delete` 已注明届时补上，端到端断言由工单 10 验收。
- 不变式（验收项 5）以状态字段层面立住：`ColumnTest` 断言停用只翻转 enabled、身份与其余状态原样保留。
- 评审轮修复：父栏目代码不存在的 404 文案、`COLUMN_HAS_CHILDREN` 错误文案不再预告尚未实现的规则、advice 中 instanceof 级联拆成两个 handler。
