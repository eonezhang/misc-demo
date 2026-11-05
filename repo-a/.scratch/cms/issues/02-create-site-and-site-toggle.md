# 02: 建站点与站点开关

**What to build:** `SUPER_ADMIN` 用站点标识和名称两个字段创建一个 `Site`，列出全部站点，并停用其中任意一个。公开接口路径带上站点判别段，站点的开关直接决定它的前台是否存在。这是跨站点隔离语义第一次真正生效。

**Blocked by:** 01 走通的骨架 — 平台超管出生并登录

**Status:** ready-for-agent

- [x] `POST /api/admin/sites` 只需 `siteCode` 与名称即可建立站点；两者之外均可后补
- [x] `siteCode` 全局唯一，重复创建被拒并返回带错误码的 problem+json
- [x] `GET /api/admin/sites` 列出全部站点及其启停状态
- [x] `PATCH /api/admin/sites/{siteCode}` 可停用与重新启用；本期不存在站点物理删除
- [x] 公开接口路径形如 `/api/public/sites/{siteCode}/...`，站点标识缺失的请求不被受理
- [x] 已停用站点的全部公开接口返回 404，而非 403 或空集合
- [x] 只有 `SUPER_ADMIN` 能建立与停用站点；`site:create` 与 `site:disable` 无法被授予任何站点内 `Role`（代码层面的硬约束，测试断言试图授予时失败）
- [x] 站点不存在与站点已停用在公开接口上表现一致（都是 404，不泄露停用事实）

## Comments

实现落点（全套件 45 条测试全绿，`./gradlew test` 约 19 秒，需 docker 在跑）：

- 两条接缝：`SiteAdministrationApiTest` / `PublicSiteToggleApiTest` 走 HTTP 主接缝（真实上下文 + Testcontainers + `java.net.http`），覆盖验收项 1–6、8；`SiteTest` / `SiteRolePermissionConstraintTest` 是领域接缝上的窄单测，覆盖聚合根不变式与验收项 7 的"试图授予即失败"。
- `Site` 聚合根在 `domain/site/`，不可变、无框架类型；`siteCode` 全局唯一由 `V2__create_site.sql` 的 `uq_site_site_code` 裁定（ADR-0001：仓储层强制）。建站不做 exists-then-save 预检，改用 `saveAndFlush` 就地触发约束、由 `SiteRepositoryAdapter` 把 `DataIntegrityViolationException` 翻译成 `SiteAlreadyExistsException` → 409 `SITE_CODE_CONFLICT`，因此并发重复建站不会漏成 500（`concurrentDuplicateCreatesNeverLeakA500` 用两个并发真实 POST 断言恰好 201/409）。沿用工单 01 `theLoginUsernameIsUniqueAcrossTheWholeDeployment` 把该异常当作唯一性信号的既有惯例。
- 前台闸门 `PublicSiteFilter`（`FilterRegistrationBean` 只覆盖 `/api/public*`，排在 Security 链之后）：路径必须带 `/sites/{siteCode}` 段；标识缺失、站点不存在、站点已停用三条分支共用同一个 `SITE_NOT_FOUND` 404 problem+json，连响应体逐字一致（`anUnknownSiteAndADisabledSiteAreIndistinguishableOnPublicEndpoints` 断言 `.body()` 相等），不泄露停用事实。启用的站点绑定进 `application/site/SiteContext` 的 `ScopedValue<Site>`，`PublicSiteController` 从上下文读取而非再解析路径。
- 平台级端点 `POST/GET /api/admin/sites`、`PATCH /api/admin/sites/{code}` 在 `StaffSecurityConfig` 按 `Permission` 判定（`ADR-0004`/"判定只看 Permission"）：权限全集里没有独立 `site:list`，故列表沿用 `site:create`、停用沿用 `site:disable`；这三个平台权限点都不可授予站点内 Role，持有 `site:create` 事实上就是平台超管标记。已登录缺权限统一 403 problem+json（`FORBIDDEN`），未登录仍是 401。
- 验收项 7 的硬约束落在 `domain/staff/SiteRolePermissions`：把 `Permission` 标注为 `platformExclusive` 的三个点装进集合即抛 `PlatformPermissionNotGrantableException`。角色到权限映射的编辑接口属于工单 04，届时写入前必须经由这个对象；本期用领域单测先钉住约束。
- 错误码：新增 `FORBIDDEN` / `INVALID_SITE_REQUEST` / `INVALID_SITE_TOGGLE` / `SITE_CODE_CONFLICT` / `SITE_NOT_FOUND`，全部走 `ApiProblemAdvice` 或过滤器层的 `problem+json`。启停请求体缺 `enabled` 用独立的 `INVALID_SITE_TOGGLE`（不复用建站的"需要 code 和名称"文案）。

评审轮（两轴：标准轴 + 规格轴）修掉的：

- **并发重复建站漏 500**：原实现 `existsByCode` 预检 + `save` 非原子，两个并发请求都过预检时后一个会拿 `DataIntegrityViolationException` 且无人映射 → 500。改为唯一约束单一裁定 + 适配器翻译，并补并发用例。
- **启停请求体复用领域不变式异常**：controller 抛 `InvalidSiteDataException`（"建站需 code 和名称"）来拒绝 `{enabled:null}`，文案与层级都不对。改为请求层的 `InvalidSiteToggleException` → `INVALID_SITE_TOGGLE`。
- **CSRF 注释失实**：原注释"此前后台只有登录这一个写操作"在新增建站/启停后已不成立。改注为明确点名本期新增写操作由工单 04 统一纳入 CSRF/CORS。
- 去掉两条弱断言：`doesNotContainKey("timezone")`（记录里根本没有该字段，恒真）和与自身同源自证的 `containsExactlyInAnyOrderElementsOf(platformExclusivePermissions())`。

评审后刻意保留（不是遗漏，勿在后续被"顺手修掉"）：

- **CSRF/CORS 仍显式关闭**：工单 01 把它明确留给工单 04，工单 04 验收项也含"状态变更接口在无 token 时被拒；登录豁免"。本期提前引入会与 04 重复、破坏 token-less 的 HTTP 主接缝，属范围外。
- **前台最小入口 `GET /api/public/sites/{siteCode}`**：规格里五个公开内容端点（首页/导航/列表/详情/标签）分别属于工单 03/05/12/13，本期尚不存在；保留这个只回 `{siteCode,name}` 的最小探针，是为了让"开关决定前台是否存在"这条不变式能在 HTTP 主接缝上被观察到，否则验收项 5/6/8 无从断言。后续端点挂在同一 `{siteCode}` 段下共用这道闸门。
- **`ScopedValue` 只绑 `currentSite` 且只覆盖公开路径**：本期只有公开请求解析单个站点；`currentStaffAccount` / `correlationId` 与 `/api/admin/sites/{code}/...` 这类按站点隔离的后台请求随工单 04 引入，再扩到同一个 once-per-request 绑定点。
- **未引入 `SiteCode` 值对象 / 未抽取 problem-json 写入小工具**：与工单 01 保留 `String username`、`AuthenticationProblemEntryPoint` 各写各的三行 setStatus/setContentType/writeValue 一致；两处 `requireXxx`、测试夹具的重复也延续既有写法。评审标为 judgement call，按"跟随既有约定、不为一次性操作造抽象"保留。
