# 站点配置的键级版本、鉴权与留痕形状

工单 03 交付十二个站点配置键的读写、公开读与变更留痕。规格只规定了"每站点一份、即时生效、
只增不改、expectedVersion 冲突回 409"，没有规定键级还是整份配置一个版本、非成员与平台超管
看到什么、以及留痕接口的路径与形状。这里记录本轮的选择。

## 决策

- **一个键一个版本号，不引入整份配置的版本。** `site_config_item` 以 `(site_id, config_key)`
  唯一，每行自带 `version`；未配置的键没有行，版本视为 0。理由：规格把乐观锁对象写成
  "SiteConfig 项"，而且两个人改站名与改页脚不应互相冲突。`expectedVersion` 缺失时回 400，
  不把"没给"当成 0（用包装类型区分）。
- **并发由库裁定，不靠先查再写。** 首次写入用 `insert ... on conflict do nothing`，
  版本推进用 `update ... where version = :expectedVersion`；影响 0 行即 409，
  响应带 `currentVersion` 与 `lastModifiedBy`（用户名）。0 行不是异常，事务不会被标记回滚，
  因此冲突响应能在同一事务里读到对方的版本与修改人。
- **鉴权在本工单落最小成员关系。** 工单 03 的验收项 1 需要"ADMIN 写、EDITOR/AUDITOR 只读、
  其它站点成员 404"，而 `SiteMembership` 原本属于工单 04。经用户确认，本工单先建
  `site_membership` 表、`SiteRole` 与只读仓储；工单 04 在此之上补成员管理接口、账号 CRUD、
  `/me`、角色到权限映射编辑与登录/账号留痕。`SiteRole` 本期只携带 `siteConfig:manage`，
  其余权限点随各自工单加入，避免无消费者的枚举常量。
- **非成员与不存在的站点统一 404。** 读要求"是本站成员"，写还要求角色持有
  `siteConfig:manage`（不满足是 403，因为对方已经知道这个站点存在）。`SUPER_ADMIN`
  不属于任何站点，因此在站内配置端点上一律 404；跨站点的配置留痕视图属于工单 15 的
  平台审计接口，不在这里为超管开一条绕过成员关系的旁路（ADR-0004）。
- **公开读用 `values` + `configured` 两个映射。** 十二个键在两边都齐全：缺失的文本/整数键
  给 null，集合键给 `[]`，`configured` 明确区分"从未配置"与"配置成空值"。
  前台因此能决定 canonical 与 og:url 是否输出，而不必猜 null 的含义。
- **留痕路径是 `/api/admin/sites/{siteCode}/config-changes`，与 `/config/{key}` 分开。**
  若放在 `/config/changes`，PUT/DELETE 会落到 `{key}` 映射上变成 400，而不是语义正确的 405。
  留痕按统一分页信封 `{items,total,page,size,totalPages}` 返回，默认 `page=0`、`size=20`、
  上限 100，最新在前；它会随每次编辑持续增长，属于规格里"审计日志"那一类内容列表，
  与站点清单这种一次性全量枚举不同（ADR-0007）。没有 PUT/DELETE 映射，仓储端口也只有
  append 与分页查询。
- **只有十二个键进配置。** 媒体大小上限、缩略图尺寸、轮询周期、缓存 TTL、连接池等运维参数
  留在 `application.yml`；切分线是"读者或编辑能感知的才进站点配置"。HTTP 测试直接断言
  后台读接口的键集合恰好等于十二个键。
- **两个地址键只校验规格写明的两条：** 必须以 `https://` 开头、结尾不得有斜杠；
  `contactEmail` 只做非空与长度（规格未定义邮箱格式规则，不擅自发明）。`timezone`
  用 `ZoneId.of` 判定，`maxTagsPerArticle` 限 5–10，`summaryMaxLength` 必须为正。

- **默认值是读取方的有效值语义，不在建站时物化。** 规格给 `timezone=Asia/Shanghai`、
  `maxTagsPerArticle=10`、`summaryMaxLength=500` 三个默认，但验收项要求建站时缺失的键在
  公开读里表现为 null/[]。因此默认值不写成配置行（否则"十二个键全部允许缺失"与"是否已配置"
  都不成立），由消费方在需要有效值时回落；本工单不提前给没有消费者的默认值读取方法。
- **公开读配置是第六个公开端点。** 规格的"公开接口共五个"写于本工单之前，而工单 03 明确
  要求站点前台匿名读配置；新增的 `/api/public/sites/{siteCode}/config` 挂在同一个
  `{siteCode}` 闸门下，停用站点同样整体 404，不新开一条绕过站点开关的路径。

## Considered Options

- 整份配置一个版本号（被否：规格写的是"SiteConfig 项"，且会让改页脚与改站名互相冲突）。
- 用 `If-Match` 表达版本（被否：规格明确要求请求体携带 `expectedVersion`，便于非浏览器消费者）。
- 把成员关系留给工单 04、本工单用已登录 + authority 占位（被否：验收项 1 无法成立，
  且会引入一个没有生产授予路径的权限）。
- 给 `SUPER_ADMIN` 开站内配置的旁路（被否：ADR-0004 说平台超管在站点之外；
  跨站点视角应由平台审计承担，而不是让站内端点同时服务两种身份）。

## Consequences

- 工单 04 实现成员管理时必须复用本工单的 `SiteMembership`、`SiteRole` 与
  `SiteMembershipRepository`，不要另建一套成员表或第二套角色判定。
- 工单 12 引入配置缓存时，写路径需要在同一处失效本站缓存；本工单的写路径已经收敛在
  `SiteConfigAdministration.update`，缓存失效点只有这一个。
- 留痕只增不改由应用层保证（没有修改/删除端点，端口只有 append）。若将来要更强的库级保证，
  需要先解决测试清理与运维归档，不能直接加禁止 UPDATE/DELETE 的触发器。
