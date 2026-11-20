# 01: 走通的骨架 — 平台超管出生并登录

**What to build:** 一个从零启动的部署里，运维者通过环境变量注入初始密码，应用创建唯一的 `SUPER_ADMIN` 账号；该账号用 JSON 登录后台拿到会话 cookie，并查询自己的身份与权限。同时把后续所有工单都要用的两个测试接缝建起来：真实应用上下文 + Testcontainers（PostgreSQL、Redis）之上的 **HTTP API 主接缝**，以及应用级 `Clock` 端口接缝。没有密码环境变量时应用拒绝启动。

本工单同时完成预重构：依赖收敛（移除 session-jdbc 与 oauth2-client）、Flyway 成为表结构唯一权威、统一错误体、虚拟线程与连接池调参。

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [x] 缺少超管初始密码环境变量时，应用启动失败并给出可定位的原因；提供后应用正常启动
- [x] 首次启动创建 `SUPER_ADMIN` 的 `StaffAccount`，用户名全局唯一，密码以 BCrypt 强度 12 落库，明文不出现在库、日志或响应里
- [x] `POST /api/admin/login` 接收 JSON 用户名密码，成功后下发会话 cookie；会话由 Spring Session Redis 承载，空闲 30 分钟后失效
- [x] 未登录访问任何 `/api/admin/**` 返回 401 且错误体是 `application/problem+json`，带机器可读的 `code`
- [x] `GET /api/admin/me` 返回当前 `StaffAccount` 的身份与其权限集合（本工单阶段只含超管的权限）
- [x] 停用账号（`enabled=false`）后其会话立即无法通过鉴权
- [x] Flyway 迁移在全新空库上从零可重复执行；`ddl-auto=none` 下应用不建任何表
- [x] HTTP 主接缝测试就位：一个真实上下文内的测试能完成"缺环境变量拒绝启动"、登录、`/me` 三条断言
- [x] `Clock` 端口可注入并可向前拨动，供后续预约发布类工单使用（本工单只交付端口本身）
- [x] 虚拟线程开启，数据源连接池上限 20，配置中体现"池不随线程数放大"的理由注释

## Comments

实现落点（13 条测试全绿，`./gradlew test` 约 15 秒，需要 docker 在跑）：

- 接缝一：`src/test/java/.../support/HttpApiSeamTest.java`（真实上下文 + Testcontainers `postgres:17` / `redis:7-alpine` + `java.net.http` 客户端，按 cookie 走真实会话）。验收断言分布在其四个子类：`SuperAdminBootstrapTest`、`AdminLoginSessionApiTest`、`DisabledStaffAccountSessionApiTest`、`SchemaOwnershipTest`。"拒绝启动"与"重启幂等"用 `SpringApplicationBuilder` 在同一对容器上再启一个真实部署来观察，不用 mock。
- 接缝二：`infrastructure/config/ApplicationClockConfig.java` 提供 `Clock` bean（生产 `Clock.systemUTC()`），`ApplicationClockPortTest` 注入可向前拨动的实现并断言应用跟着走。轮询入口本身属于工单 11。
- 超管出生：`application/staff/SuperAdminProperties`（密码为空即在绑定阶段抛 `IllegalStateException`，消息点名 `CMS_SUPER_ADMIN_PASSWORD`）+ `application/staff/SuperAdminBootstrap`（已存在则不重建）+ `infrastructure/startup/SuperAdminBootstrapRunner`（`@DependsOnDatabaseInitialization`，表已就绪）。
- 表结构唯一权威：`db/migration/V1__create_staff_account.sql`；`SchemaOwnershipTest` 断言库里的表集合恰好等于迁移文件里 `create table` 声明的集合（外加 flyway 自己的历史表），因此 Hibernate 偷建表会立刻红。
- 依赖收敛：移除 `spring-boot-starter-session-jdbc`、`spring-boot-starter-security-oauth2-client`（及其 test starters）；新增 Flyway、`spring-boot-testcontainers`、Testcontainers postgresql（2.x 的坐标改名后为 `testcontainers-postgresql` / `testcontainers-junit-jupiter`，版本仍随 Boot BOM 的 2.0.5）。`application.properties` 与 `application.yml` 的重复配置合并到 yml 一处。

刻意留给后续工单的口子（不是遗漏）：

- CSRF 目前显式关闭（`StaffSecurityConfig` 里有注释），由工单 04 建立；因此登录接口现在不带 token。
- 账号创建/停用接口、密码强度策略、登录失败限流、审计留痕 → 工单 04。本工单的"停用后失效"用直接改库的 `enabled=false` 做前置。
- `ScopedValue` 的 once-per-request 上下文还没有消费者（没有站点上下文可读），到工单 02 建站点与站点开关时接入。
- dev profile 的种子数据 → 工单 15。

评审轮（两轴：标准轴 + 规格轴）修掉的：

- **会话固定**：手工登录过去直接把 SecurityContext 存进登录前已存在的会话。现在走 `ChangeSessionIdAuthenticationStrategy`（`AuthenticatedSessionEstablisher`），`loggingInAgainReplacesTheSessionIdentifierInsteadOfReusingTheSignedInOne` 守着它——把策略摘掉这条测试立刻变红。
- **用户名枚举**：`DaoAuthenticationProvider` 的停用检查发生在密码比对之前，错密码也会回 `ACCOUNT_DISABLED`，错误码就成了探测用户名是否存在的手段。现在 `UserDetails` 不带停用状态，停用检查移到密码验过之后（`StaffSessionLogin`），由 `aWrongPasswordAgainstADisabledAccountStillOnlySaysBadCredentials` 与 `aDisabledAccountCannotStartANewSessionEither` 两面夹住。
- **密码散列落盘**：默认档原本开着 `hibernate.orm.jdbc.bind: TRACE`，建号那条 INSERT 的参数（BCrypt 散列）会写进日志文件。SQL 与参数绑定日志整体搬进 `application-dev.yml`，默认档安静。
- 分层收敛：controller 不再自己拼 SecurityContext；"会话 ↔ 账号"的三处重复（`/me`、每请求守卫、登录复查）收敛到 `CurrentStaffAccount`；权限码字符串的映射收敛到 `StaffAccount.permissionCodes()`；`StaffSecurityConfig` 按"链的构成"与"认证管理器"分成两个配置类。
- 测试的非空洞性：30 分钟空闲超时会和 Spring Session 自己的默认值撞车，所以补了 `theIdleSessionTimeoutFollowsConfigurationRatherThanTheFrameworksOwnDefault`（另起一个部署配 2 分钟，看会话 TTL 是否跟着走）；`ddl-auto=none` 补了直接断言；时钟用例加了 `@AfterEach` 归还账号表，不再依赖类执行顺序。

评审后仍刻意保留的（不是遗漏）：

- `anyRequest().permitAll()` 让 springdoc（`/v3/api-docs`、`/swagger-ui/**`）与 actuator 匿名可达。暴露面收敛是工单 15 的活儿，这里不动。
- 没做 `Username` 值对象：用户名归一现在只发生在两处边界（登录入参 `strip()`、领域工厂 `trim()`），等工单 04 有建号接口与"跨站点也不得重复"的策略要表达时再提升成类型。
- 不写上断言日志内容：spec 规定除"日志本身是交付物"外不断言日志；密码散列那条改为用配置层（默认档关 SQL 日志）来保证。

五轴复检（correctness / readability / architecture / security / performance）第二轮结果：

- **必须改，已改**：登录请求体读不出 JSON 时走的是 Boot 默认错误体（`application/json`，没有 `code`），绕开了统一错误体这条契约。现在 `HttpMessageNotReadableException` 由 `ApiProblemAdvice` 接住，回 400 `application/problem+json` + `code=MALFORMED_REQUEST_BODY`，并且不回显提交内容（默认体把原始 payload 片段写进 message，登录请求里那就是明文密码）。
- **变异测试**：对本工单新增的条件逐个反向修改并跑套件。最初 9 个点里 3 个存活，据此补了用例：缺 username 的登录（`loginWithoutAUsernameIsRejectedWithoutSayingAnythingAboutThePassword`）、会话指向的账号消失时按未登录处理而非 500（`aSessionWhoseAccountIsGoneIsUnauthenticatedRatherThanAFiveHundred`）、领域工厂拒绝空用户名（`anAccountIsNotAStaffAccountWithoutALoginUsername`）。会话固定与停用检查顺序两处修复在第一轮就用同样的方式验证过。
- 死代码与可见性：`Permission.toString()` 无调用方，删除。
- 补的安全断言：会话 cookie 必须 `HttpOnly`（`theSessionCookieIsNotReadableFromScript`）。
- 变异测试累计 14 个点（含 `StaffAccountEntity` 映射与 `disable()` 返回副本两处新结构），全部被测试捕获；`entity-mapping-ignores-enabled` 与 `disable-returns-self` 各让停用相关的 3 条用例变红，说明持久化映射不是空洞覆盖。
- 按 `AGENTS.md` 收敛的分层：`domain` 不再含 JPA 注解——`StaffAccount` 是不可变领域对象，表形状由 `infrastructure/persistence/StaffAccountEntity` 承担，适配器双向映射；`AdminLoginController` 不再依赖 `infrastructure`，会话落地改走 application 的出站端口 `AuthenticatedSessionWriter`（实现在 infrastructure），依赖方向回到 `interfaces -> application -> domain`。


第二轮记为已知、不在本工单处理的：

- 会话 cookie 目前没有 `Secure`，SameSite 用 Spring Session 默认值。Admin UI 是独立源的浏览器消费者，带凭据跨源时两者都要显式定（`SameSite=None; Secure` + CORS 白名单），归工单 04 的 CSRF/CORS 条目；届时 TLS 终结在 nginx，`Secure` 才有意义。
- 每请求一次账号读取（`DisabledStaffAccountSessionGuard`）：走 username 唯一索引的单行查询，后台流量下不构成瓶颈；真成热点时在工单 04 引入 RBAC 时按会话缓存，而不是现在猜测。
- springdoc（`/swagger-ui/**`、`/v3/api-docs/**`）与 actuator 仍匿名可达（`anyRequest().permitAll()`），归工单 15 的暴露面收敛。
- 测试里的 Redis 探针用 `KEYS`：只打在自己的临时容器、键数量个位数，不换 SCAN。
- `AdminLoginController`（interfaces）依赖 `AuthenticatedSessionEstablisher`（infrastructure）：两者都是边缘适配器，CLAUDE.md 允许适配器之间互相接线；若工单 02 之后这类接线变密，再把它提到 interfaces 层。
