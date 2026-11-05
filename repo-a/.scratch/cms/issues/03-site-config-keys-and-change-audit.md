# 03: 站点配置十二个键与变更留痕

**What to build:** 站点 `ADMIN` 编辑本站的 `SiteConfig`（十二个键：站名、标语、logo 媒体引用、备案号、联系邮箱、页脚文案、站点默认关键词、时区、每篇标签上限、摘要长度上限、媒体访问前缀、站点前台根地址），改动即时生效，并且每一次改动都留下只增不改的旧值/新值/操作人/时间记录。站点前台可匿名读到本站配置。

**Blocked by:** 02 建站点与站点开关

**Status:** ready-for-agent

- [x] 站点 `ADMIN` 可读写本站配置；EDITOR 与 AUDITOR 只读；其它站点成员一律 404
- [ ] 建站点时十二个键全部允许缺失，缺失键在公开读接口里表现为空集合或 null，而不是报错
- [ ] 媒体访问前缀与站点前台根地址保存时校验：必须以 https 开头、结尾不得有斜杠；不合格保存被拒并给出字段级错误码
- [ ] 每篇标签上限只接受 5 到 10；摘要长度上限为正整数；时区非法值被拒
- [ ] 每次配置变更产生一条留痕（键、旧值、新值、操作人、时间），留痕接口可查询且不支持修改与删除
- [ ] 配置项更新携带 `expectedVersion`，他人已改时返回 409 并在响应中给出对方版本号与最后修改人
- [ ] 媒体大小上限、缩略图尺寸、轮询周期、缓存 TTL、连接池等运维参数不出现在任何配置接口里（切分线：读者或编辑能感知的才进站点配置）
- [ ] 公开读接口可取到十二个键的当前值与"是否已配置"的可判别信息，供前台决定 canonical 与 og:url 是否输出

## Comments

实现落点（`./gradlew test` 全绿，需 docker 在跑）：

- **领域**（`domain/site/`）：`SiteConfigKey` 十二个键各自持有值类型与校验规则（两个地址键 https/无尾斜杠、标签上限 5–10、摘要长度为正、时区必须是 `ZoneId`）；`SiteConfigValue` 用 sealed 类型区分文本/整数/文本集合，类型不符在进入存储前即被拒；`SiteConfigItem` 是"一个键一行、各自带版本号"的聚合，版本冲突由 `revise` 判定；`SiteConfigChange` 是只增不改的留痕。
- **成员关系**：工单 03 验收项 1 需要站点内角色，而 `SiteMembership` 原本属于工单 04；经用户确认，本工单先落 `site_membership` 表、`SiteRole`、`SiteMembership` 与只读仓储。读要求"是本站成员"，写还要求角色持有 `siteConfig:manage`；非成员与不存在的站点统一 404，角色无写权限回 403。`SUPER_ADMIN` 不属于任何站点，因此站内配置端点对它 404（跨站配置留痕视图属于工单 15 的平台审计）。
- **持久化**：`V3__create_site_membership.sql` / `V4__create_site_config.sql`；值以 JSON 文本存储，编解码按 `ValueKind` 断言。并发不靠先查再写：首次写入 `insert ... on conflict do nothing`，版本推进 `update ... where version = :expectedVersion`，影响 0 行即 409，响应带 `currentVersion` 与 `lastModifiedBy`（用户名）。
- **HTTP**：`GET/PUT /api/admin/sites/{siteCode}/config[/{key}]`、`GET /api/admin/sites/{siteCode}/config-changes`、`GET /api/public/sites/{siteCode}/config`。公开读用 `values` + `configured` 两个映射，十二个键在两边都齐全：缺失的键给 null，`defaultKeywords` 给 `[]`。留痕走统一分页信封 `{items,total,page,size,totalPages}`（默认 20、上限 100、最新在前），路径与 `/config/{key}` 分开，避免 PUT/DELETE 落到 `{key}` 上变成 400 而非 405。
- **错误码**：`INVALID_SITE_CONFIG`（带 `errors: {键: 规则码}` 字段级错误）、`UNKNOWN_CONFIG_KEY`、`CONFIG_VERSION_CONFLICT`（带 `currentVersion` / `lastModifiedBy`）。

关键决策记录在 `docs/adr/0008-site-config-versions-authorization-and-audit-shape.md`：键级版本、库裁定并发、最小成员关系、超管在站点之外、公开读形状、留痕分页、默认值不物化、第六个公开端点。

测试：`SiteConfigApiTest`（HTTP 主接缝，21 条）覆盖全部九项验收与站点隔离、停用站点 404、分页；`SiteConfigItemTest`（领域接缝，11 条）钉住值类型、两个地址键、5–10、正整数、时区与版本冲突。评审轮按标准轴/规格轴各一个独立上下文并行复审，修掉：成员关系贫血（权限判断移入 `SiteMembership.grants`）、留痕无分页（改为统一信封并加上限）。

五轴评审轮用变异测试逐个反向修改守卫并跑套件，发现五处守卫没有用例捕获：删掉 expectedVersion 必填检查、负页码检查会让请求落成 500，删掉权限守卫、留痕追加与 configured 标记则行为静默错误。据此补了 5 条 HTTP 主接缝用例（缺失 expectedVersion、缺失/null value、非字符串关键词、负页码与 size=0、SUPER_ADMIN 在站内 404），重跑变异全部被杀。同轮把缺失 value 的字段码从 `VALUE_TYPE_MISMATCH` 纠正为 `VALUE_REQUIRED`，并按 AGENTS.md“No deprecated APIs”把 Jackson 3.1 已弃用的 `JsonNode.isTextual()` 换成 `isString()`。

刻意保留（不是遗漏）：`SUPER_ADMIN` 在站内配置端点 404（ADR-0004，跨站视图留给 15）；配置键不能"取消配置"（规格要求值在保存时校验，没有定义删除语义）；三个默认值不写成配置行（验收要求缺失键在公开读里是 null/[]，默认值属于消费方的有效值语义，见 ADR-0008）。
