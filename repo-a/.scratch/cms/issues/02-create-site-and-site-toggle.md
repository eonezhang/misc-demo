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
- 平台级端点 `POST/GET /api/admin/sites`、`PATCH /api/admin/sites/{code}` 在 `StaffSecurityConfig`：建站（POST）由 `site:create` 把关、停用/启用（PATCH）由 `site:disable` 把关，判定只看 `Permission`（ADR-0004、验收项 7）；这两个平台权限点都不可授予站点内 Role。列表（GET）只需登录 `.authenticated()`，不绑平台权限点——权限全集没有 `site:list`，把它绑到 `site:create` 是规格外推断（第二轮评审改掉，见下）；`siteCode` 本就出现在公开 URL，全量清单不含内容/成员，不算越权。建站/停用缺权限统一 403 problem+json（`FORBIDDEN`），未登录仍是 401。详见 `docs/adr/0007`。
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
- **未引入 `SiteCode` 值对象 / 未抽取 problem-json 写入小工具**：与工单 01 保留 `String username`、`AuthenticationProblemEntryPoint` 各写各的三行 setStatus/setContentType/writeValue 一致；测试夹具的重复也延续既有写法。评审标为 judgement call，按"跟随既有约定、不为一次性操作造抽象"保留。

第二轮评审（`/code-review` 对 `e4b0eec...HEAD`，两轴各一个全新上下文的并行子代理）修掉：

- **约束冲突翻译过宽**（规格轴 c）：`SiteRepositoryAdapter.save` 原先把**任何** `DataIntegrityViolationException` 都翻成 `SITE_CODE_CONFLICT`，会把字段超长、未来 NOT NULL/check 甚至 PATCH 的更新错误误报成"站点已存在" 409。现在只在**新建站点**（`id()==null`）且根因点名 `uq_site_site_code` 时才翻译，其余原样上抛；同时在 `Site.create` 按列宽（code≤64、name≤200）做领域边界校验，超长输入直接 400 `INVALID_SITE_REQUEST`。新增用例 `oversizedSiteCodeOrNameIsRejectedAsA400NotMisreportedAsAConflict` 与 `SiteTest.codeAndNameAreBoundedByTheStoredColumnWidths`。
- **并发用例无超时/取消**（标准轴 hard，AGENTS.md §Concurrency）：`Future.get()` 无界会挂住套件。改为 15 秒有界 `get`、`finally` 里取消未完成任务并 `executor.close()`，显式满足边界/超时/取消/异常传播/资源清理五项。
- **`enable()`/`disable()` 重复**（judgement call）：两份只差布尔值的 copy 构造收敛到私有 `withEnabled(boolean)`。
- **`PLAIN_MEMBER` 命名**（Mysterious Name）：它是后台账号登录名，却用了 GLOSSARY 里 `SiteMembership` 的 Avoid 同义词 "member"，改名 `PLAIN_STAFF_USERNAME`。
- **`INVALID_SITE_REQUEST` 文案**：从"需要 code 和名称"改成"缺失或超长"，覆盖新增的超长分支。

第二轮评审中按用户确认的决策（涉及 public API / 安全边界，按 AGENTS.md §Execution Rules 先问后改，记在 `docs/adr/0007`）：

- **列表鉴权放宽容**：`GET /api/admin/sites` 从 `hasAuthority(site:create)` 改为 `.authenticated()`，移除规格未定义的推断；用例改成 `aPlainStaffAccountCanListSitesButCannotCreateOrToggleThem`，断言普通后台账号能列（200）、不能建/停（403）。建站与启停仍由 `site:create`/`site:disable` 把关。
- **列表保持裸数组**：不套 `{items,total,page,size,totalPages}`。站点清单是全量、非分页的平台枚举，不属于规格里那批可分页内容列表；套信封会捏造分页语义并破坏刚交付的形状。统一信封留给工单 12 等真正分页列表。
- **前台最小探针保留**：`GET /api/public/sites/{siteCode}` 作为让"开关决定前台是否存在"这条不变式在 HTTP 主接缝上可观测的唯一手段保留（两轮规格轴都标为 scope creep，用户确认保留）。五真实公开内容端点属工单 03/05/12/13，挂同一 `{siteCode}` 段共用闸门。

依既有约定刻意未改（judgement call，跟随工单 01）：`SiteRolePermissions` 本期无生产调用方但验收项 7 明确要求该硬约束 + "试图授予即失败"的测试，消费方是工单 04 的角色映射编辑器；`String siteCode` 不提值对象；problem-json 三行写入与测试夹具重复不抽工具。
