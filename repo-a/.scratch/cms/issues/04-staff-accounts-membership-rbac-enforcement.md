# 04: 后台账号、站点成员关系与 RBAC 真正生效

**What to build:** `SUPER_ADMIN` 创建 `StaffAccount`、把人通过 `SiteMembership` 放进某个 `Site` 并赋予站点内 `Role`，从此不同 `Permission` 的持有者打同一个接口得到不同结果。登录与账号变更全部留痕，弱口令在线穷举被限流挡住，cookie 会话下的状态变更受 CSRF 保护。

**Blocked by:** 02 建站点与站点开关

**Status:** ready-for-agent

- [x] 创建账号时强制密码策略：至少 12 位、含大小写与数字、不得与用户名相同；不合格返回字段级错误
- [x] 登录用户名全局唯一，跨站点也不得重复
- [x] `SUPER_ADMIN` 可停用账号（不可删除）、可设置他人临时密码，并在留痕中记录重置事件
- [x] 账号更新携带 `expectedVersion`，被他人改过时返回 409 并给出对方版本号与最后修改人（乐观锁覆盖的五类可编辑聚合中的最后一类，其余由工单 03、05、06、08 验收）
- [x] `SUPER_ADMIN` 可把账号加入站点并赋 EDITOR/AUDITOR/ADMIN；可调整其在某站点的角色；同一账号可在不同站点持有不同角色
- [x] 站点 `ADMIN` 只能列出与调整**本站**成员，触达他站成员时返回 404
- [x] `GET /api/admin/me` 返回该账号在所有站点上的 `[{siteCode, role, permissions[]}]`
- [ ] 接口鉴权只看 `Permission` 不看 `Role` 名：给 EDITOR 加上 `article:approve` 后它能通过审核（证明映射可编辑生效），且三个内置角色不可删除（映射可编辑与授权生效已验；真正调用审核端点要等工单 09 落地，见 Comments）
- [x] 全局角色到权限映射仅 `SUPER_ADMIN` 可编辑，站点 `ADMIN` 尝试编辑被拒
- [x] 登录成功与失败、账号创建、停用、密码重置均产生只增不改的留痕，可经审计接口查询
- [x] 同一"用户名 + 客户端 IP"5 分钟内失败 5 次后锁定 15 分钟，锁定计数存 Redis，锁定期间的失败提示可区分于密码错误
- [x] 状态变更接口在无 CSRF token 时被拒；登录接口豁免
- [x] CORS 允许来源取自环境变量白名单并携带凭据，白名单为空时不放行任何跨源请求


## Comments

实现落点（`./gradlew test` 全绿，需 docker 在跑；共 112 条测试）：

- **RBAC**：`role_permission` 全局表（V5）存三个内置角色的权限集合，种子与规格 §RBAC 一致；`SiteRole` 不再携带权限，`RoleAdministration` 提供 `GET /api/admin/roles` 与 `PUT /api/admin/roles/{role}/permissions`，写入前经 `SiteRolePermissions` 挡住平台独占权限。`SiteConfigAdministration` 的写权限改读映射，因此给 EDITOR 加上 `siteConfig:manage` 后同一配置接口从 403 变 200（`RolePermissionApiTest`）。
- **平台账号治理**：`POST/GET /api/admin/staff-accounts`、`PATCH /api/admin/staff-accounts/{id}`。密码策略在 `domain/staff/PasswordPolicy`；建号与临时密码共用。用户名全局唯一由 `uq_staff_account_username` 裁定并翻译成 409。账号更新用 `version` + 条件更新，冲突回 409 并带 `currentVersion` 与 `lastModifiedBy` 用户名。停用/启用/重置密码都写留痕。
- **站点成员**：`GET/POST/DELETE /api/admin/sites/{siteCode}/members`。SUPER_ADMIN 持 `siteMembership:manage` 可触达任何站点并可把人加入站点；站点 ADMIN 需是本站成员且角色持 `staffAccount:manage`，但只能调整**已在站内**的成员，尝试把站外账号拉进来会被拒绝（403）；非成员与他站成员统一 404。`GET /api/admin/me` 新增 `sites: [{siteCode, role, permissions[]}]`。
- **留痕**：`staff_audit_log` 记录登录成功/失败/锁定、账号创建/启用/停用、密码重置、角色到权限映射变更（`ROLE_PERMISSIONS_CHANGED`，detail 记录角色与新集合）、成员关系变更；无 update/delete 入口；`GET /api/admin/audit-logs` 分页最新在前，仅 SUPER_ADMIN 可达。
- **限流**：`RedisLoginAttemptAdapter` 以 `cms:login:failures:*` 与 `cms:login:lock:*` 分桶，5 分钟 5 次失败锁定 15 分钟；第五次仍回 `BAD_CREDENTIALS`，第六次起 429 `LOGIN_LOCKED`；成功登录清零；密码正确但账号停用只留痕不计数。
- **CSRF/CORS**：`.csrf().spa()` + `XSRF-TOKEN` / `X-XSRF-TOKEN`，`/api/admin/login` 豁免；`CsrfScopeFilter` 让公开路径跳过 CSRF，前台响应不再带 CSRF cookie。CORS 白名单来自 `CMS_CORS_ALLOWED_ORIGINS`，`allowCredentials=true`，空白名单拒绝一切跨源请求（`CsrfAndCorsApiTest`）。
- **决策记录**：`docs/adr/0009-staff-governance-rbac-and-session-boundaries.md`。
- **一处实测边界**：`article:approve` 的审核端点属于工单 09，本工单能证明的是"映射可编辑、`/me` 立即反映、同一权限判定驱动真实接口"（用 `siteConfig:manage` 在配置接口上验证）；审核动作的调用点由工单 09 接上后即生效。
- **变更的既有测试**：`SuperAdminBootstrapTest` 中重复用户名的期望从 `DataIntegrityViolationException` 改为领域异常 `StaffUsernameAlreadyExistsException`（唯一约束仍在库层，适配器负责翻译成 409）；`DisabledStaffAccountSessionApiTest` 的 `disable()` 改为携带操作人 id。
