# 账号治理、RBAC 映射、登录限流与 CSRF/CORS 边界

工单 04 交付后台账号的创建/停用/临时密码、站点成员关系、可编辑的全局角色到权限映射、
登录与账号留痕、登录失败限流，以及 cookie 会话下的 CSRF 与 CORS 边界。规格写清了业务规则，
但没有写清权限映射存哪里、平台账号端点用哪个权限点把关、留痕与账号的删除关系、
限流键的形状与第五次失败算不算锁定、以及公开接口是否应该被 CSRF cookie 污染。这里记录本轮的选择。

## 决策

- **角色到权限映射存库，枚举不再携带权限。** `role_permission(role, permission)` 是全局唯一的一份，
  三个内置角色（EDITOR/AUDITOR/ADMIN）仍由 `SiteRole` 枚举定义，但没有创建/删除入口；
  种子映射写在 `V5__staff_governance_rbac_and_audit.sql`。`SiteRole` 不再有 `permissions()`，
  避免代码默认值与可编辑映射形成第二份真相。站点配置与成员管理的鉴权都按当前库里的映射判定，
  给 EDITOR 加上 `siteConfig:manage` 后同一接口立刻从 403 变 200，证明判定只看 Permission。
- **平台治理统一由 `siteMembership:manage` 把关。** 权限全集里只有 `site:create`、
  `site:disable`、`siteMembership:manage` 三个平台独占权限；账号创建/停用/临时密码、
  全局角色映射、平台审计都挂在 `siteMembership:manage` 上（它永不可授予站点内角色）。
  站点成员端点不放在 URL 层，而是由应用层区分：持该平台权限的 SUPER_ADMIN 可触达任何站点；
  否则要求是本站成员且角色持 `staffAccount:manage`（站点 ADMIN 的种子里有），
  非成员与不存在的站点统一 404。这样站点 ADMIN 触达他站成员得到 404 而不是被 URL 规则统一成 403。
- **`/me` 增加 `sites: [{siteCode, role, permissions[]}]`。** 平台权限仍在原来的 `permissions` 字段；
  站点内权限按当前映射实时计算。前端只认权限码，不解析角色名。
- **账号乐观锁用 `version` + `last_modified_by`，条件更新由库裁定。** `PATCH /api/admin/staff-accounts/{id}`
  必须带 `expectedVersion`；`update ... where version = :expected` 影响 0 行即 409，
  响应带 `currentVersion` 与 `lastModifiedBy`（用户名）。账号不做物理删除，只能停用。
- **密码策略落在领域对象，建号与临时密码共用。** 至少 12 位、含大小写与数字、不得与用户名相同；
  违规以 `errors: {password: 规则码}` 返回。临时密码同样受策略约束。
- **留痕只增不改，actor/subject 存用户名快照。** `staff_audit_log` 记录登录成功/失败/锁定、
  账号创建/启用/停用、密码重置、成员关系变更；没有 update/delete 端点，仓储端口只有 append 与查询。
  账号外键使用 `on delete set null`：生产不允许删账号，人工清理库时留痕仍可凭用户名快照保留。
  角色到权限映射的每次编辑也写一条 `ROLE_PERMISSIONS_CHANGED`（detail 记录角色与新集合），
  因为规格把审计日志当作"超管可自我扩权"的补偿控制。查询走 `GET /api/admin/audit-logs`
  （分页信封、最新在前），过滤条件留给工单 15 的平台审计。
- **限流按"用户名 + 客户端 IP"分桶，计数与锁定分两个 Redis 键。**（限流键形状已由 ADR-0020
  取代：只按用户名分桶；本条其余行为不变。）5 分钟内失败 5 次触发锁定
  15 分钟；第五次仍按 `BAD_CREDENTIALS` 回应，下一次起返回 429 `LOGIN_LOCKED`，
  与密码错误可区分。成功登录清空两个键。密码正确但账号停用不算一次猜测，只留痕不计数。
  客户端 IP 取 `request.getRemoteAddr()`，不信任可伪造的转发头。
- **CSRF 采用 SPA cookie 模式，且只作用于 `/api/admin/**`。** `CookieCsrfTokenRepository` 下发可被脚本读取的
  `XSRF-TOKEN`，状态变更必须回填 `X-XSRF-TOKEN`；`/api/admin/login` 豁免，否则无法先取得会话。
  公开站点前台跳过 `CsrfFilter`，因此不会收到 CSRF cookie，保持匿名、无会话、可被 CDN 缓存。
- **CORS 白名单只来自环境变量。** `CMS_CORS_ALLOWED_ORIGINS`（逗号分隔）、`allowCredentials=true`、
  绝不使用 `*`；白名单为空时任何带 Origin 的跨源请求都被拒绝。

## Considered Options

- 给账号/角色端点单独造平台权限点（被否：规格把自定义权限点列为 Out of Scope，且第三个平台独占点
  已经明确表达"管人/管角色"）。
- 让 `SiteRole` 继续携带默认权限、映射只做覆盖（被否：会出现"删掉映射后是否回落到默认"的二义性）。
- 账号版本用 JPA `@Version`（被否：需要与条件更新、409 响应字段对齐；显式条件更新更容易断言）。
- 第五次失败直接返回锁定错误（被否：验收写的是"5 次后锁定"，第五次本身仍是一次正常的密码错误，
  从第六次起才进入锁定窗口）。
- 为公开接口保留 CSRF cookie 以统一机制（被否：会破坏前台的匿名与缓存语义，且公开面没有状态变更）。

## Consequences

- 工单 09 的审核端点必须继续用 `article:approve` 这样的 Permission 判定；本工单已证明映射可编辑、
  且 `/me` 会立即反映新权限，审核动作本身随该工单落地。
- 站点 ADMIN 的成员管理权力来自种子映射里的 `staffAccount:manage`；若 SUPER_ADMIN 把它从 ADMIN 移除，
  站点 ADMIN 会立即失去成员管理能力（403），这是可编辑映射的预期后果。
- 前端必须从 `XSRF-TOKEN` cookie 读值并回填 `X-XSRF-TOKEN`；登录响应已提前下发该 cookie。
- 账号列表与审计查询当前返回裸数组/分页信封但没有筛选参数；真正的跨站点筛选属于工单 15。
