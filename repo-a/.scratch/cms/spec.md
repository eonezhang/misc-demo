# CMS 站点内容与配置系统 — 实现规格

Status: ready-for-agent

来源：`docs/cms-req.md`（原始需求）+ 设计讨论的收敛结果。词汇以根目录 `GLOSSARY.md` 为准；架构约束见 CLAUDE.md 与 `docs/adr/0001..0015`。

## Problem Statement

运营一个内容站点时，写作、审核、上线三件事目前没有任何系统承载：作者把 Markdown 和文字稿散落在本地文件里，图片靠人肉拷到某个目录，"这篇文章能不能公开"只存在于口头约定，站点结构（栏目、导航、首页放哪几篇）由前端代码硬编码。改一次首页要发一次版；一篇没写完的稿子被误发出去无人能拦；同一个站点的配图被另一篇文章引用后就被改得面目全非。

多站点上线后问题成倍：站点之间内容、标签、栏目、媒体混在一起，任何人都可能读到别的站点的未发布稿子，而"这个站点属于谁、谁能改"没有任何记录。

## Solution

一个只提供后端 REST API 的内容与配置服务（headless）。它承载四类东西：

1. **站点**（Site）：多个站点共存于一个部署、一个库，内容按站点彻底隔离，站点之间互不可见（ADR-0001）。
2. **内容与流程**：文章从草稿到线上的全过程——两份彼此独立的状态（线上事实 `PublicationState` 与内容审核阶段 `ReviewState`）、审核即发布（ADR-0002）、可预约的未来发布、撤回必须重新过审才能再上线。
3. **站点结构即数据**：站点配置（12 个键）、栏目树、导航（由栏目生成）、首页版式（三类有序模块）、标签词表，全部由后台维护并通过 API 输出，前端不再是唯一真相。
4. **媒体**：上传经服务端中转落入本地存储，图片同步生成缩略图，文件由 nginx 直接对外服务，库内只存相对地址，完整地址由站点配置里的访问前缀拼出（ADR-0005）。

后台账号是全局的 `StaffAccount`，角色按站点通过 `SiteMembership` 授予；权限用 RBAC 判定；站点之外有一个 `SUPER_ADMIN` 负责建站点、建账号、把人放进站点（ADR-0004）。站点前台只读、匿名、完全无会话，且本期不存在读者账号与订阅关系。

## User Stories

### 站点与账号治理

1. 作为 SUPER_ADMIN，我想创建站点时只填站点标识和名称，以便先占地盘、后补配置，不必在建立那一刻凑齐十个参数。
2. 作为 SUPER_ADMIN，我想创建后台账号并设置初始密码，以便让作者和审核人能够进入后台。
3. 作为 SUPER_ADMIN，我想把某个账号加入某个站点并赋予该站点内的角色，以便一个人可以在 A 站写稿、在 B 站审核。
4. 作为 SUPER_ADMIN，我想停用而不是删除账号，以便审核留痕与配置留痕里的人永远指向一个真实存在过的账号。
5. 作为 SUPER_ADMIN，我想停用某个站点，以便在站点出问题时让它的公开接口整体下线，而数据与媒体全部保留。
6. 作为 SUPER_ADMIN，我想查看全局的角色到权限映射并编辑它，以便在不改代码的前提下调整某类账号能做什么。
7. 作为 SUPER_ADMIN，我想独占建站点、管账号、赋角色、改权限映射这几项权力，以便站点管理员无法把自己抬到平台级。
8. 作为站点 ADMIN，我想列出本站成员及其角色，以便清楚谁在这个站点里有什么权力。
9. 作为站点 ADMIN，我想调整成员在本站内的角色，以便人员分工变化时不必新建账号。
10. 作为任意后台账号，我想登录后拿到"我在每个站点上的角色与权限清单"，以便前端按权限显示入口、而不是靠猜。
11. 作为新部署的运维者，我想通过环境变量注入初始超管密码、缺失时应用直接拒绝启动，以便不会出现一个没有主人的系统或一个写死在脚本里的默认口令。
12. 作为后台账号，我想在空闲 30 分钟后会话自动失效，以便共享机器上的登录态不会一直留着。
13. 作为后台账号，我想改自己的密码，以便不需要麻烦超管。
14. 作为安全负责人，我想在连续登录失败后被临时锁定，以便弱密码不会被在线穷举。
15. 作为安全负责人，我想看到登录成功与失败、账号创建与停用、密码重置的留痕，以便事后能还原一次入侵的经过。

### 登录与访问控制

16. 作为 EDITOR，我想用用户名和密码登录后台，以便开始写作。
17. 作为 EDITOR，我想明确无法访问站点前台之外的任何审核动作入口，以便流程上不存在"自己写完自己批"的通道。
18. 作为审计者，我想让"作者与审核人是同一人"这件事被系统硬性拒绝，而不只是靠自觉，以便审核这道闸门真实存在。
19. 作为站点 A 的任意角色，我想访问站点 B 的文章时得到 404 而不是 403，以便系统不会泄露"站点 B 存在这篇文章"。
20. 作为 Visitor，我想完全不需要登录或 cookie 就能读站点前台，以便前台可被任意缓存层与 CDN 服务。

### 文章的创作与结构

21. 作为 EDITOR，我想创建文章并只填标题就能存为草稿，以便先占个位置再慢慢写。
22. 作为 EDITOR，我想给文章写一段独立于正文的摘要，以便未获授权者与列表页只展示这一段。
23. 作为 EDITOR，我想用 Markdown 写正文并可插入图片、视频、音频，以便不必手写 HTML。
24. 作为 EDITOR，我想在正文里用媒体标识引用已上传的媒体，以便换 CDN 或改文件名时正文不用重写。
25. 作为 EDITOR，我想给文章指定一张封面图且可以不指定，以便列表页与分享卡片有图可用、缺图时前台自行降级。
26. 作为 EDITOR，我想手工填写文章的短链接标识（slug）并保证本站唯一；首次发布后该 slug 不可修改，以便前台 URL 稳定且可控。
27. 作为 EDITOR，我想把文章归到唯一一个栏目下，以便站点信息架构保持一棵干净的树而不是多重归属。
28. 作为 EDITOR，我想给文章贴 0 到上限个标签，以便简单稿子不被强制打标签、长稿子也不会挂十个标签当垃圾场。
29. 作为 EDITOR，我想在挂标签时直接新建一个尚不存在的标签而不用先找人申请，以便写作流程不被词表审批打断。
30. 作为 EDITOR，我想输入标签时自动复用同名（忽略大小写、去首尾空格）的已有标签，以便不会出现 `Travel` 与 `travel` 两个各挂三篇的标签。
31. 作为 EDITOR，我想给文章选择"免费可读"或"需订阅可读"，默认前者，以便少数深度内容预先标好可见性意图。
32. 作为 EDITOR，我想为文章填可选的 SEO 标题、描述、关键词与分享图，以便搜索引擎与社交卡片不用拿正文凑。
33. 作为 EDITOR，我想留空 SEO 字段而由系统按固定规则兜底，以便不必每篇都手写一遍站点名后缀。
34. 作为 EDITOR，我想修改自己草稿或已发布文章的下一版，而不影响当前已上线版本，以便读者在新版本通过审核前持续看到原内容。
35. 作为 EDITOR，我想看到别人在本站的草稿标题（但不能改），以便协作时知道谁在写什么。
36. 作为 EDITOR，我想在提审之后无法再改动这份内容，以便审核人看到的和最终上线的是同一份。
37. 作为 EDITOR，我想在提审后、被审前主动撤回提交，以便发现错字时不用等审核人打回。
38. 作为 EDITOR，我想在保存草稿时即使引用了还不存在的媒体也照样存得下（只给警告），以便可以先占位、稍后再补图。
39. 作为 EDITOR，我想在提审时被系统拦住"引用了不存在或已停用的媒体"，以便绝不会有坏图的稿子走到审核人面前。
40. 作为 EDITOR，我想在提交时因标签超上限而得到明确报错而不是被静默截断，以便我知道自己多挂了几个。
41. 作为 EDITOR，我想在保存时如果别人已经改过这篇文章就收到冲突提示，以便我不会把自己的稿子覆盖到别人刚写好的版本上。
42. 作为 EDITOR，我想看到这篇文章上一次由谁在什么时候改过，以便冲突后知道找谁对齐。

### 审核与发布

43. 作为 EDITOR，我想把草稿提交进审核队列并附一句说明，以便审核人知道改动重点。
44. 作为 AUDITOR，我想列出本站所有待审内容并最新提交的排前面，以便知道自己在队列里的位置。
45. 作为 AUDITOR，我想看到送审内容的完整正文与媒体呈现效果，以便审的就是将上线的那一份。
46. 作为 AUDITOR，我想认可一篇内容并选择“立即上线”或“指定一个未来时间上线”，以便一次审核动作同时决定发布计划。
47. 作为 AUDITOR，我想打回一篇内容且必须写理由，以便作者知道要改什么而不是反复猜。
48. 作为 AUDITOR，我想在打回后由作者继续修改并重新提审，以便被打回的稿子不会死在一个特殊状态里。
49. 作为 AUDITOR，我想拒绝审核自己提交的内容，以便系统层面的自审自批禁令在我身上同样生效。
50. 作为 AUDITOR，我想撤回一篇已上线的文章且必须写理由，以便线上出现错误内容时我能立刻止血且事后能解释为什么消失。
51. 作为 AUDITOR，我想在两人同时审核同一篇内容时后一人得到失败提示，以便不会出现两次审核结论互相覆盖。
52. 作为 ADMIN，我想在紧急情况下撤回文章（即使不是我审的），以便审核人下班时线上事故仍有人能处理。
53. 作为任何人，我想通过审核历史看到每篇内容谁在何时认可以或打回了什么、理由是什么，以便“审核即发布”这件事可追责。
54. 作为 EDITOR，我想在文章被撤回后继续编辑它，以便修订后重新走审核再上线，而不是另建一篇丢掉历史。
55. 作为 AUDITOR，我想撤回过的内容必须重新过审才能再上线，以便“曾经通过”不会变成永久通行证。
56. 作为 AUDITOR，我想对尚未上线的已通过内容只能“作废预约”而不是“撤回”，以便撤回这个词严格表示“线上内容消失”。
57. 作为 ADMIN，我想删除一篇文章（软删），以便彻底废弃的稿子不再出现在任何列表里，同时数据仍可追溯。
58. 作为 ADMIN，我想在文章仍处于上线或已通过状态时被拒绝删除并被告知要先撤回，以便“删除”不会造成线上内容凭空消失。

### 预约发布

59. 作为 AUDITOR，我想把一次认可排到未来某个时刻生效，以便节假日稿件可以提前定稿。
60. 作为 AUDITOR，我想把预约限制在“两分钟后到九十天内”，以便不会误设一个已过去的时间导致行为不确定。
61. 作为运维者，我想让应用停机两小时后错过的预约在恢复时立刻补发，以便预约不会因为重启而丢失。
62. 作为运维者，我想保证多个实例同时扫到同一批到期内容时只上线一次，以便不会重复发布或重复生成留痕。
63. 作为 AUDITOR，我想在到期时目标站点已被停用的情况下预约被自动作废并留下记录，以便不必人工去清理一串无效计划。
64. 作为站点 ADMIN，我想修改站点时区而不改变任何已排期内容的实际触发时刻，以便展示口径调整不会意外提前或推迟上线。

### 站点前台消费（外部前端）

65. 作为 Visitor，我想请求首页版式并得到一组有序模块（最新、指定栏目、精选），以便不依赖前端硬编码就能换首页排布。
66. 作为 Visitor，我想首页模块里被撤回的文章与被停用的栏目自动跳过，以便整页不会因为一篇撤回而报错。
67. 作为 Visitor，我想浏览由栏目生成的导航树，以便栏目调整后台不用通知前端。
68. 作为 Visitor，我想按栏目或标签分页浏览文章列表，并可只按标题模糊匹配，以便组织站点前台的分类页。
69. 作为 Visitor，我想在列表里读到标题、摘要、标签、栏目、发布时间、阅读数与封面地址，以便渲染卡片。
70. 作为 Visitor，我想打开一篇文章时如果它标为"需订阅"而我没有订阅权利，就只拿到摘要且正文根本不在响应里，以便正文不会先下发再被前端藏起来。
71. 作为 Visitor，我想在响应里看到这篇文章的可见性策略与"订阅后可读"的提示所需数据，以便前端渲染付费墙文案。
72. 作为 Visitor，我想阅读被认可上线的免费文章全文，且正文里的媒体元素带有可直接使用的完整地址，以便图片视频立即能显示。
73. 作为 Visitor，我想拖动视频进度条，以便长视频可以跳看（由 nginx 的字节范围支持承担）。
74. 作为 Visitor，我想让阅读计数在我成功读到正文时增加一次，以便作者看得到大致关注度。
75. 作为前端开发者，我想让响应错误体是统一的 problem+json 且带机器可读的错误码，以便按码做本地化提示而不是解析文案。
76. 作为前端开发者，我想用统一的分页参数与响应结构（页码、每页条数、排序白名单、总数），以便一套组件服务所有列表。
77. 作为前端开发者，我想从 OpenAPI 文档直接生成类型，以便接口漂移能被立刻发现。

### 媒体

78. 作为 EDITOR，我想通过后台上传接口把文件交给系统，以便不必登服务器放文件。
79. 作为 EDITOR，我想上传 jpg/png/gif 图片时系统同步生成一张缩略图，以便列表与首页不必下载原图。
80. 作为 EDITOR，我想在上传非图片类型（视频音频）时不需要缩略图，以便上传不必为它们设计降级分支。
81. 作为 EDITOR，我想让缩略图生成失败时整个上传失败并告诉我原因，以便不会出现"上传成功但前台永远没缩略图"的静默故障。
82. 作为 EDITOR，我想上传上限内的视频（200MB 级）而不把服务器内存打爆，以便大文件走流式落盘。
83. 作为 EDITOR，我想在文件超过上限时于传输途中被中止且不留半成品，以便磁盘不会被失败上传塞满。
84. 作为安全负责人，我想让声称是 mp4/mp3/wav 的文件接受文件头签名核验，以便不会有人把一个伪装的 HTML 或脚本塞进公开目录被直接吐给浏览器。
85. 作为 EDITOR，我想在媒体库里浏览本站所有媒体（不分归属人）并可复用，以便同一张图不必被十个部门各传一次。
86. 作为 EDITOR，我想按类型、原始文件名、上传人和时间筛选媒体，以便在库里找得回一张上个月的图。
87. 作为 ADMIN，我想删除一张从未被任何内容引用的媒体，以便清理误传的图。
88. 作为 ADMIN，我想在删除被引用（包括草稿中或线上版本中）的媒体时被拒绝，以便绝不会出现线上正文坏图。
89. 作为运维者，我想让库里的媒体地址是相对路径，以便换域名换 CDN 只改站点配置的一个键。
90. 作为运维者，我想在站点没配访问前缀时，正文里的媒体占位保持原样并打出警告日志，以便坏图是可见可查的故障而不是被悄悄裁掉的内容。

### 站点配置与信息架构

91. 作为 ADMIN，我想设置站名、标语、logo、备案号、联系邮箱、页脚文案与站点默认关键词，以便前台展示有出处。
92. 作为 ADMIN，我想设置本站时区，以便排期与时间展示符合本地习惯。
93. 作为 ADMIN，我想设置每篇文章的标签数量上限（5 到 10 之间）与摘要长度上限，以便内容规范可调而不必改代码。
94. 作为 ADMIN，我想设置媒体访问前缀与站点前台根地址，以便拼出可分享与给搜索引擎的绝对地址。
95. 作为 ADMIN，我想在保存两个地址类配置时被校验（必须 https 开头、结尾无斜杠），以便一个手误不会造成全站资源失效。
96. 作为 ADMIN，我想编辑栏目（名称、标识、排序、启用）并维持最多两层的树，以便信息架构简单到可以被理解。
97. 作为 ADMIN，我想停用某个栏目而它下面的已发布文章照常可读，以便"从导航里摘掉一个栏目"不等于"把上百篇文章下线"。
98. 作为 ADMIN，我想在有已上线文章的情况下无法删除栏目只能停用，以便避免删除操作连带悬空一批文章。
99. 作为 TAG 相关角色，我想合并两个含义相同的标签（把甲的引用全部转到乙并停用甲），以便词表自由生长之后还能收拾干净。
100. 作为 ADMIN，我想重命名标签并立即反映到所有文章，以便错别字不必靠建新删旧来修。
101. 作为 EDITOR，我想无法物理删除有引用的标签，以便同事正在用的标签不会被我一声不响地摘掉。
102. 作为 ADMIN，我想编排首页版式的模块顺序与每个模块的条数（1 到 20），以便运营首页不需要发版。
103. 作为 ADMIN，我想在精选模块里手工挑选具体文章并标记横幅位，以便重点内容有确定的展示位置。
104. 作为 SUPER_ADMIN，我想查看配置变更留痕（旧值、新值、谁、何时），以便一处文案变了能查到是谁改的。
105. 作为 SUPER_ADMIN，我想查看跨站点的审计日志，以便平台级排查不受单站点视角限制。
106. 作为 EDITOR，我想从当前线上版本开始编辑已发布文章的下一版，保存修改后仍让读者看到旧版本，直到审核通过。
107. 作为 EDITOR，我想在更新中修改正文及文章属性，但这些变化都在审核通过前保持未公开。
108. 作为 AUDITOR，我想同时查看当前线上版本、待审核 Revision 和结构化差异，以便基于具体改动作出审核决定。
109. 作为 AUDITOR，我想预约已发布文章更新的生效时间，且到期前读者持续看到旧版本，到期后整篇切换到新版本。
110. 作为 AUDITOR，我想作废尚未生效的预约更新，并保留 Revision 内容供作者继续修改和重新提审。

## Implementation Decisions

### 形态与边界

- 交付物只有后端 REST 服务与 springdoc OpenAPI 契约；Admin UI 与 Site Front 是外部消费者，不在本仓库实现。
- 与相邻的 TripCRM 脚手架（api-gateway / auth-server / organization 相关表）**零耦合**：不复用其身份体系、不接它的表、不被它路由。本系统自持后台账号与登录。
- 严格遵循 CLAUDE.md 的四层分包（domain / application / infrastructure / interfaces），Spring 类型不得进入 domain；不出现贫血的巨型 controller/service。
- 领域不变式由领域对象持有：状态迁移、标签上限、slug 合法性、自审自批禁令、跨站点隔离、媒体引用完整性都写成有名字的对象行为，而不是散在校验器里。

### 站点与账号模型

- `Site` 是聚合根：`siteCode` 全局唯一、名称、`enabled`、创建时间。不做物理删除，只能停用。
- 建站点必填只有 code 与名称；配置缺失时公开接口返回空集合而非报错（媒体占位除外，见下）。
- `StaffAccount` 全局，登录用户名全局唯一；密码以 BCrypt（强度 12）存储；只有 `enabled` 停用开关，无删除；本期无自助找回密码（改密只能由 SUPER_ADMIN 设临时密码后线下告知）。
- `SiteMembership(staffAccount, site, role)`：账号在站点内的角色。本期**不引入自定义角色**，站点内角色固定三个：EDITOR、AUDITOR、ADMIN。
- `SUPER_ADMIN` 是站点之外的平台级账号，由启动 bootstrap 创建（初始密码取自环境变量，缺失则拒绝启动）。`site:create`、`site:disable`、`siteMembership:manage` 三个权限点只属于它，且**不可被编辑进任何站点内角色**（代码层面的硬约束）。
- 唯一性范围：`siteCode` 与登录用户名全局唯一；文章 slug、标签归一化名称、栏目标识**站点内唯一**；`DELETED` 文章的 slug 立即释放可复用。
- 密码策略：≥12 位、含大小写与数字、不得与用户名相同。
- 登录失败限流：同一"用户名 + 客户端 IP"在 5 分钟内失败 5 次锁定 15 分钟，计数存 Redis。会话空闲超时 30 分钟。

### RBAC

- 权限点以枚举形式在代码中定义（避免字符串拼写漂移），角色到权限的映射存库、全局唯一、仅 SUPER_ADMIN 可编辑；三个内置角色不可删除。
- 权限点全集：`article:create` `article:update` `article:submit` `article:withdrawSubmission` `article:approve` `article:reject` `article:withdraw` `article:cancelScheduledPublication` `article:delete` `article:readAny` `revision:readHistory` `tag:attach` `tag:rename` `tag:merge` `tag:deactivate` `tag:delete` `column:manage` `siteConfig:manage` `staffAccount:manage` `media:upload` `media:delete` `media:readAny` `reviewRecord:read`，加上超管专属的 `site:create` `site:disable` `siteMembership:manage`。
- 种子映射：EDITOR = create/update/submit/withdrawSubmission/`article:readAny`（可看不可改他人内容）/`tag:attach`/`media:upload`/`media:readAny`/`revision:readHistory`/`reviewRecord:read`；AUDITOR = `article:readAny`/approve/reject/withdraw/`article:cancelScheduledPublication`/media:readAny/`revision:readHistory`/`reviewRecord:read`（**无 create/update，因此自审自批在权限与不变式两层都被挡住**）；ADMIN = withdraw/`article:delete`/`article:readAny`/`column:manage`/`siteConfig:manage`/`staffAccount:manage`/`tag:rename`/`tag:merge`/`tag:deactivate`/`tag:delete`/`media:delete`/`media:upload`/`revision:readHistory`/`reviewRecord:read`（**无 approve/reject，也无 cancelScheduledPublication**）。
- "管理者不参与审核"是种子约定而非安全边界：映射可编辑意味着 SUPER_ADMIN 可自我扩权（见 ADR-0002 后果段）。审计日志是这条的补偿控制。
- 判定只看 Permission，不看 Role 名。

### 内容模型与两份状态（核心）

- `Article` 聚合根持有 **`PublicationState`（NOT_PUBLISHED / PUBLISHED / WITHDRAWN）**——描述线上事实，不因编辑动作改变。
- 每份 `Revision` 持有 **`ReviewState`（DRAFT / IN_REVIEW / REJECTED / APPROVED）**——描述该份内容的审核阶段。活动 DRAFT/REJECTED Revision 可编辑并以版本号区分变化；提审后锁定，审核通过后不可再编辑。一篇文章可以有多份历史 Revision，但同一时间最多一份活动 Revision。
- `PublishedVersion` 是当前对前台生效的那份内容，由审核通过或预约到期时从 Revision 冻结产生。替换时旧线上快照只保留一份历史快照；完整 PublishedVersion 历史、回滚和任意历史版本比较不在范围内。
- 文章首次发布或已发布文章更新时，编辑接口在没有活动 Revision 时从当前 PublishedVersion 创建活动 Revision；已有 DRAFT/REJECTED 活动 Revision 时继续编辑它；IN_REVIEW/APPROVED 活动 Revision 不可编辑。更新中的 Revision 包含标题、摘要、正文 Markdown/HTML、封面、栏目、标签、访问策略和 SEO 字段，审核前这些字段都不改变线上 PublishedVersion。
- 迁移与不变式（线上侧）：NOT_PUBLISHED →(approve) PUBLISHED；PUBLISHED →(withdraw，必填理由) WITHDRAWN；WITHDRAWN →(重新 approve) PUBLISHED。**WITHDRAWN 再上线必须重新过审**，"曾经通过"不构成永久通行证。
- 迁移与不变式（内容侧）：DRAFT →(submit) IN_REVIEW；IN_REVIEW →(approve) APPROVED；IN_REVIEW →(reject，必填理由) REJECTED →(编辑) DRAFT；IN_REVIEW →(作者撤回提交) DRAFT。**IN_REVIEW 期间该 Revision 锁定不可编辑**。首次发布的 APPROVED Revision 立即或预约成为 PublishedVersion；已发布文章更新的 APPROVED Revision 在生效前仍是活动 Revision，读者继续看到旧 PublishedVersion。
- 新 Revision 审核通过并生效后保留为不可变历史 Revision，并清除活动 Revision 引用；下一轮编辑创建新的活动 Revision。已发布文章的 `slug` 首次发布后不可修改，领域层和接口层均返回 `PUBLISHED_ARTICLE_SLUG_IMMUTABLE`。
- 已发布文章存在 DRAFT、REJECTED、IN_REVIEW 或 APPROVED 活动 Revision 时，公开接口始终只读取当前 PublishedVersion，不暴露未发布修改。后台详情同时返回线上版本、活动 Revision、两者差异及两套状态。
- 撤回线上文章时保留活动 Revision 的完整修改内容；无论其处于 DRAFT、REJECTED、IN_REVIEW 还是已预约的 APPROVED，均清除提交信息与预约时间并回到 DRAFT。撤回后重新上线必须重新提审和审核。
- 已通过但尚未到预约时间的活动 Revision 不允许用 `article:withdraw` 单独撤回；使用 `article:cancelScheduledPublication` 作废预约，保留修改内容、清除预约和提交资格并回到 DRAFT。若 Article 当前仍为 PUBLISHED，`article:withdraw` 可撤回现有线上版本，同时按上一条使活动 Revision 失效并回到 DRAFT。
- `DELETED` 为软删终态：仅持 `article:delete` 者可执行；PUBLISHED 或有已预约 APPROVED 活动 Revision 时禁止直接删，必须先撤回或作废预约。已撤回文章允许 ADMIN 直接软删，未完成活动 Revision 随文章失效；历史 Revision、PublishedVersion 快照和 ReviewRecord 保留但不再可读。删除后不出现在任何列表与前台，slug 立即释放可复用。
- 预约时间挂在被通过的那份 Revision 上，与首次发布和再发布语义一致。
- `AccessPolicy` = FREE（默认）/ SUBSCRIBED，挂在 Revision 快照上；生效后的 PublishedVersion 同步保存它。
- 字段上限：标题 ≤200，正文 Markdown ≤100000，摘要 ≤500（走站点配置），slug 4–80 且必须匹配 `^[a-z0-9]+(?:-[a-z0-9]+)*$`，栏目名 ≤50，标签名 1–30，URL 与邮箱类 ≤254，SEO 标题 ≤70、描述 ≤170、关键词最多 10 个且每个 ≤30。
- `CoverImage`（`coverMediaId`）可空、不强制，提审不因其缺失而拒绝；为空时前台列表不显示图。

### 审核即发布与预约发布

- Approve 直接触发发布（ADR-0002）：预约时间为空即立即上线，非空则写入 UTC 瞬时并进入待生效。系统内不存在独立的人工“发布”动作。
- 对首次发布，预约生效前公开详情仍不可见；对已发布文章更新，预约生效前文章继续公开但只返回旧 PublishedVersion。预约到期时以同一事务将预约 Revision 替换为当前 PublishedVersion，旧线上快照只保留一份历史快照，并追加发布留痕。
- 触发机制（ADR-0006）：每 30 秒一轮数据库轮询，`FOR UPDATE SKIP LOCKED` 取到期项，保证多实例幂等且只替换一次；停机错过的预约在下一轮立即补发（判据是 `预约时间 <= now`）。
- 预约合法区间：当前时间 +2 分钟至 +90 天（下限避免与轮询周期赛跑）。
- AUDITOR 可通过 `article:cancelScheduledPublication` 作废已通过但尚未生效的预约更新。作废保留 Revision 内容，清除预约和提交资格，Revision 回到 DRAFT，并在 ReviewRecord 中记为 `SCHEDULE_VOIDED`；读者继续看到旧 PublishedVersion。
- 撤回线上文章时，保留未发布 Revision 内容，但清除其 `publishAt`、提交信息和审核资格，统一回到 DRAFT；这一步与撤回在同一事务中完成。已软删文章同样不应保留可发布的活动预约。若轮询因并发竞态仍读取到已撤回或已软删文章的残留到期预约，则作废该预约、清空时间并留下 `SCHEDULE_VOIDED` 留痕，作为兜底而非常规撤回路径；站点停用时预约可保留至到期，再由轮询作废。以上业务作废不报错、不重试；基础设施故障不写业务作废记录并允许重试。
- `publishAt` 一律存 UTC 瞬时；站点 `timezone` 只影响录入与展示，改时区**绝不改变已存预约的实际触发时刻**。

### 可见性与订阅

- 遮蔽发生在**后端**：无订阅权利者请求正文时，响应里不含正文字段（含 HTML 与 Markdown 两个字段都不下发），只给标题、摘要、标签、栏目、发布时间、可见性策略与阅读数。
- `SubscriptionPolicy` 是 domain 侧端口，本期由一个**恒返回"无权利"**的适配器实现；`Subscriber` 身份如何取得不在范围内。
- `Preview` 恒等于 `Summary`（无"更多"分隔符、无按比例截断）；`Summary` 是纯文本、独立于正文存在、永远公开。
- SUBSCRIBED 文章本期对所有 Visitor 永久只露摘要，直到将来替换该端口实现为止；接口透传 `accessPolicy` 供前端渲染"订阅后可读"文案。
- 阅读计数（`ViewCount`）只在**成功返回正文**时 +1：被遮蔽成摘要的访问不计数，后台预览走后台接口不计数。前台无身份、无 cookie、无防刷，因此该数字被明确定性为"指示性"，不用于任何考核或结算。计数走数据库原子自增，不用乐观锁、不经 Redis 计数链路。

### 标签

- 词表**开放**：EDITOR 在挂标签时可直接创建新标签（`tag:attach`）。
- 归一化规则：去首尾空白 + 大小写不敏感后视为同一标签并复用既有实体；不做同义词与繁简归一。
- 每篇 0 到上限个；上限是站点配置键（默认 10，允许 5–10）；超上限时**保存/提审报错**，绝不静默截断。
- `tag:rename` / `merge` / `deactivate` / `delete` 仅 ADMIN。重命名即时反映到所有文章；合并 = 把甲的全部引用转到乙并停用甲；有引用的标签禁止物理删除，只能停用（停用标签不可再被选，历史文章保留）。

### 正文、渲染与永久链接

- 录入格式 Markdown；写路径完成渲染与净化，Markdown 与 HTML **双字段入库**，审核通过时两者一起冻结进线上版本（ADR-0003）。
- 净化白名单：渲染产物允许 `video` / `audio` / `source` / `img`（及必要属性）；**禁 `iframe`**；作者手写的原始 HTML 中 `script` / `style` / `on*` 一律剥离。作者不能借正文注入可执行内容。
- 正文内嵌媒体语法：图片用 `![alt](media://<id>)`；视频与音频用显式指令块 `:::video{id}:::` / `:::audio{id}:::`（可带封面媒体 id）。
- **HTML 内不写死媒体绝对地址**，只保留 `media://` 占位；读取时由服务端做纯字符串替换注入"站点配置前缀 + 相对地址"（ADR-0005）。渲染与净化仍在写路径，读时只拼地址。
- 净化白名单或媒体语法变更需运行 `--rerender-all` 启动参数触发的一次性全库重写任务（不暴露 HTTP 接口，避免误触发全库重写）。该任务是本决策的必要组成部分。
- 永久链接：slug 由 EDITOR/ADMIN 手工填、站内唯一、首次发布前可修改；**文章首次发布后不可修改**，接口与领域层均返回 `PUBLISHED_ARTICLE_SLUG_IMMUTABLE`。不做 slug 历史；已发布后不存在改 slug 导致旧链接 404 的迁移流程。
- 前台路由形态为 `/articles/{slug}`（由外部前端固定，**不含栏目**），因此换栏目不影响已发布文章的链接。

### 媒体与存储

- 存储抽象为 domain 端口（写入、删除、相对地址解析），本期实现只有**本地文件系统**；抽象层不预留对象存储分支实现。
- 上传一律服务端中转（multipart 流式落盘，绝不全量入内存），不做 presigned 直传。落盘路径 `{siteRoot}/{siteCode}/{yyyyMM}/{uuid}.{ext}`，文件名一律 UUID，原始文件名只入库供展示与筛选、不进 URL。
- 落盘顺序与失败语义：先流式写文件 → 生成缩略图 → 成功后插库；插库失败则删除刚写入的两个文件（尽力回滚）；回滚失败留孤儿文件 + ERROR 日志。本期**不做孤儿清理、不做内容哈希去重**（重复上传即新资产）、**不做站点媒体配额**。
- 大小上限：图片 ≤10MB，音视频 ≤200MB；**边写边计数**，超限即中止并删除半成品。Servlet 侧 multipart 上限必须高于 200MB（容器默认 1MB 会直接拒）。
- 类型白名单：`jpg` `png` `gif` `webp` `mp3` `wav` `mp4`。webp 由 `org.sejda.imageio:webp-imageio` 提供 ImageIO 解码/编码，使其与其他图片格式一样可解码、可生成缩略图。
- 类型校验强度：图片以"能否被解码"为准（解码失败即拒绝，顺带保证缩略图必然生成）；音视频额外做**手写文件头签名核验**（mp4 的 `ftyp`、mp3 的 `ID3`/帧头、wav 的 `RIFF`），不引入新库。理由是"伪装成 mp4 的文件被 nginx 原样吐给浏览器"构成真实的存储型内容注入面。
- 缩略图：长边 480px、统一 JPEG、上传时同步生成、生成失败即拒绝整个上传；gif 缩略图为静帧（可接受）；原图永久保留；文件一经写入**不可就地替换**，任何改动都是新建媒体资产。
- 媒体读取由 **nginx 直接服务，应用不提供媒体读取接口**：不签名、不鉴权、不做应用层 Range（nginx 原生支持，供视频拖动）。唯一越权防线是不可猜文件名，且 nginx 必须关闭目录列表。
- 完整对外地址 = 站点配置 `mediaAccessPrefix` + 库内相对地址；缩略图为 `{媒体相对地址}/thumbnail` 形式由同一前缀拼出。
- 前缀缺失时：占位保持 `media://` 原样输出 + 每次记 WARN（坏图是可见故障），不裁内容、不返回 503。
- 删除保护：媒体被任何 Revision 或 PublishedVersion 引用即禁止删除。后台所有账号共享同一站点媒体库（无按人隔离），只记上传者与上传时间用于留痕。同一文章可重复引用同一媒体。
- 提审时**硬校验**正文引用的所有媒体存在、属于本站点且未停用；保存草稿只警告不拒绝。
- 审核人看到的是同一份已冻结渲染内容（送审 Revision 与上线内容一致），不存在"审的和发的不是同一份"。

### 站点配置（12 个键，每站点一份）

- 键集合：`siteName`（必填）、`tagline`、`logoMediaId`、`icpNumber`、`contactEmail`、`footerText`、`defaultKeywords`、`timezone`（默认 `Asia/Shanghai`）、`maxTagsPerArticle`（默认 10，合法 5–10）、`summaryMaxLength`（默认 500）、`mediaAccessPrefix`、`sitePublicBaseUrl`。
- `mediaAccessPrefix` 与 `sitePublicBaseUrl`：保存时校验必须 `https://` 开头、结尾无斜杠；**允许缺失**（建站点只填 code+名称）。`sitePublicBaseUrl` 缺失时 SEO 的 canonical 与 og:url 返回 null，不拼半截地址。
- 明确**不进**站点配置（走 `application.yml`）：媒体大小上限、缩略图尺寸、轮询周期、缓存 TTL、连接池、multipart 上限。切分原则是"读者或编辑会感知的进配置，运维参数不进配置"。
- 生效方式：即时生效 + 变更留痕（旧值/新值/操作人/时间），**不做配置的草稿态与回滚**。仅站点 ADMIN 可写（`siteConfig:manage`）。

### 信息架构与首页版式

- `Column`：栏目树**最多两层**，有 `enabled` 与 `order`；导航**由栏目生成**，不引入独立的菜单实体；停用栏目只影响导航与栏目聚合页，**其下已上线文章照常可访问**；有上线文章的栏目禁止删除，只能停用。
- 文章与栏目：**恰好归属一个**（上线前必填，作为不变式）。栏目是信息架构归属，标签是正交的检索维度，标签不进导航。
- 首页版式：一套首页（不做多页面版式），由**三类**有序模块组成——`LATEST`（最新文章，参数：条数、可选限定栏目）、`COLUMN`（指定栏目，参数：栏目、条数、是否含子栏目）、`FEATURED`（手工挑选的文章 id 列表，可标记横幅位）。条数 1–20。不做 `TAG`/`SINGLE` 模块，不做热门榜模块。
- 模块引用的文章被撤回或栏目被停用时**自动跳过该项**（不报错、不阻塞渲染）；若整模块被跳空则该模块不出现在响应里。
- 版式变更同样落配置留痕。
- SEO：`Article` 与 `Column` 都带可选的 SEO 标题/描述/关键词/分享图（引用图片媒体 id），由 EDITOR 编辑、AUDITOR 不因 SEO 打回；留空走固定兜底规则（标题 = `"{标题} | {站名}"`，描述 = 摘要截断至 160 字符），**兜底模板不做成可配字符串**。

### API 契约

- 路径分区：`/api/public/sites/{siteCode}/**`（匿名只读）与 `/api/admin/sites/{siteCode}/**`（需登录 + RBAC）；平台级端点不带站点段：`POST/GET /api/admin/sites`、`PATCH /api/admin/sites/{code}`、`GET/POST /api/admin/staff-accounts`、`PATCH /api/admin/staff-accounts/{id}`、`GET/POST/DELETE /api/admin/sites/{code}/members`、`GET /api/admin/roles`、`PUT /api/admin/roles/{role}/permissions`、`GET /api/admin/audit-logs`（跨站点、仅 SUPER_ADMIN）。
- 公开接口共五个：首页版式、导航（栏目树）、文章列表、文章详情（按 `slug`）、标签聚合列表。媒体读取不占接口（nginx 直出）。
- 不做 URL 版本号；破坏性变更由 OpenAPI 契约与前端协调承担。
- 错误统一 RFC 9457 `application/problem+json`，额外带机器可读 `code` 字段供前端本地化；冲突用 409，跨站越权与目标不存在统一 404。
- 分页统一：`page`（0 基）、`size`（前台 ≤50、后台 ≤100）、`sort`（白名单）；响应结构 `{items,total,page,size,totalPages}`。
- 后台列表筛选：文章支持 `status`（多选，指线上与审核两侧）、`columnId`、`tagId`、`accessPolicy`、`authorId`、`q`（标题模糊）、`updatedFrom/To`、`sort ∈ {updatedAt,createdAt,title,status}`（默认 `-updatedAt`）；媒体支持 `type`、`q`（原始文件名）、`uploaderId`、`createdFrom/To`；审核队列支持 `status`（默认 IN_REVIEW）、`sort` 含 `submittedAt`；审计日志支持站点/人员/类型/时间过滤。
- 后台文章详情分别提供当前 PublishedVersion（若有）和活动 Revision（若有），并返回 `publicationState`、活动 `reviewState`、`hasUnpublishedChanges`、`pendingPublishAt`、Revision 版本号及最后修改人；已发布文章的审核队列项同时提供线上版本、待审核 Revision 和场景类型。
- 后台列表支持现有筛选，并在每项返回 `publicationState`、`pendingRevisionReviewState`、`hasUnpublishedChanges`、`pendingPublishAt`；不将线上状态与审核状态压成单一枚举。
- 审核队列继续使用现有接口，队列项按 Revision 标识并带 `publicationType ∈ {INITIAL_PUBLICATION, CONTENT_UPDATE, REPUBLISH}`。
- 增加 `GET /api/admin/sites/{siteCode}/articles/{articleId}/diff`：返回当前 PublishedVersion 与活动 Revision 的结构化差异及双方版本号。首次发布且有 Revision 时 `baseline: null`，所有字段作为新增；无活动 Revision 时返回 409 `ARTICLE_DIFF_NOT_AVAILABLE`。DRAFT、REJECTED、IN_REVIEW 和已批准待预约的 Revision 均可查看差异。
- 差异接口仅限文章作者、拥有 `article:readAny` 的本站工作人员及可访问对应待审队列项的 AUDITOR；跨站访问统一 404。
- 新增 `POST /api/admin/sites/{siteCode}/articles/{articleId}/scheduled-publication/cancellation`，要求 `article:cancelScheduledPublication`；只作废已通过且尚未生效的预约，保留修改内容并回到 DRAFT。
- 已完成的历史 Revision 与历史 PublishedVersion 快照不出现在公开响应和普通列表中；历史内容读取受 `revision:readHistory` 限制，不提供完整历史版本列表或回滚接口。
- 公开文章列表与详情的所有可见内容字段（标题、摘要、正文、封面、栏目、标签、访问策略与 SEO）均从当前 PublishedVersion 读取；公开接口不暴露活动 Revision、差异、审核状态或预约信息。
- 前台列表**不接受 `status` 参数**（只看得见已上线内容是线上不变式，不是可选过滤项），可筛 `columnCode`、`tagSlug`、`q`，可排 `publishedAt`、`views`。
- 前台列表每项字段：`slug`、`title`、`summary`、`columnCode`、`tags[]`、`publishedAt`、`views`、`accessPolicy`、`coverMediaUrl`。
- 登录：`POST /api/admin/login` 收 JSON（非 form-urlencoded）并下发 SESSION cookie；`POST` 登出；`GET /api/admin/me` 返回该账号在所有站点上的 `[{siteCode, role, permissions[]}]`，前端据此隐藏入口与按钮。
- CSRF 保护保留（cookie 会话下的状态变更必须带 token），登录接口豁免；CORS 允许来源由环境变量注入的白名单、`credentials=true`，**绝不用 `*`**。
- 所有可编辑资源的更新请求体显式携带 `expectedVersion`（不用 `If-Match`，便于非浏览器消费者处理），冲突返回 409 并带上对方版本号与最后修改人（不做 diff）。

### 并发、留痕与安全

- 乐观锁（版本号）覆盖五类可编辑聚合：`Article` 及其活动 Revision、`Column`、`Tag`、`SiteConfig` 项、`StaffAccount`。纯计数（阅读数、点赞已出范围）不加锁、走原子自增。**审核动作、预约生效、预约作废和撤回同样受乐观锁保护**：两人同时审、编辑与审核并发、轮询与人工撤回并发时，后者失败并被告知版本已因他人动作前进。
- 三类留痕，只增不改：配置变更留痕、审核历史（`ReviewRecord`：谁/何时/结论/理由，含 Revision 标识与版本、发布场景、撤回理由、预约生效和预约作废；不保存差异文本）、账号与登录事件（登录成功与失败、账号创建与停用、密码重置）。`ReviewRecord.conclusion` 至少支持 `APPROVE`、`REJECT`、`WITHDRAW`、`PUBLISH`、`SCHEDULE_VOIDED`；`publicationType` 支持 `INITIAL_PUBLICATION`、`CONTENT_UPDATE`、`REPUBLISH`，非发布动作为空。
- 提审并发：同一文章同时最多一份活动 Revision，已通过或已完成的 Revision 不可编辑；同一 Revision 的多次提交由版本号与审核记录区分，不做自动合并。
- 生产 profile 关闭 SQL 语句与参数绑定日志；日志严禁输出正文、密码、签名类机密。
- Actuator 只暴露 `health`（details 不对公网），`metrics/env/configprops` 一律关闭。

### 运行时、基础设施与数据模型

- 表结构权威为 Flyway 迁移，`spring.jpa.hibernate.ddl-auto=none`（禁 update 与 validate）。本次多 Revision 变更以新的 Flyway 迁移实施，不修改已发布的迁移。
- 历史数据迁移：保留现有 Revision ID；当前 PublishedVersion 与内容相同的 Revision 直接关联为历史 Revision；若两者内容不同，保留现有 Revision 作为活动编辑版本，并为 PublishedVersion 建立/关联对应历史快照；没有 PublishedVersion 的文章保留草稿 Revision。迁移不伪造历史审核记录或差异快照。
- 业务表全部带站点外键（除 `Site`、`StaffAccount`、`Role`、角色到权限映射、以及超管级审计之外的平台级表）。隔离由仓储层强制（查询必须带站点谓词），不依赖调用方自觉。
- 会话存储：Spring Session **Redis**，移除 `session-jdbc`（两者共存时存储由谁胜出不确定）。前台完全无会话。
- 缓存：Caffeine 进程内、TTL 60 秒、写时本地失效；只缓存"读多写少"的配置类数据（站点配置、栏目树、标签、首页版式），**缓存 key 必须含站点标识**；文章详情响应不做服务端缓存（正文读一次即一次，且需要计数）。接受多实例下最长 60 秒的配置陈旧，不把内容缓存挤进 Redis。
- 虚拟线程开启（`spring.threads.virtual.enabled=true`），Hikari 池由 5 提到 **20**（PostgreSQL `max_connections=100`）。
- 结构化并发只在两处使用：首页版式聚合（并行取各模块文章摘要）、批量媒体引用校验（多 id 并行解码与签名核验）。其余单表读写不强行使用。
- `ScopedValue` 承载 `currentStaffAccount`、`currentSite`、`correlationId`，由 once-per-request 过滤器绑定，domain/application 层从 ScopedValue 读取，显式替换任何自研 ThreadLocal。Spring 框架内部（事务同步器、SecurityContext 持久化、EntityManager 绑定）的 ThreadLocal 视为不可控例外，已在 ADR 中记录。
- 依赖新增：Flyway、Testcontainers、Caffeine、Thumbnailator（唯一新增的第三方功能依赖，纯 Java、无传递依赖）。移除 `spring-session-jdbc`、`spring-security-oauth2-client`（本期不使用）。
- 本地开发用本仓库自建 `docker-compose.dev.yml`：postgres:17（5432）、redis:7（6379、dev 无密码）、nginx:1.27-alpine（挂载与 app 共享的 `./var/uploads`，关闭 `autoindex`、开启 `sendfile`），该上传目录进 `.gitignore`。不与相邻项目的 compose 复用。
- 集成测试走 Testcontainers（本地已有 `postgres:17`、`redis:7-alpine`、`testcontainers/ryuk:0.14.0`），与 dev compose 的固定端口实例互不干扰（随机端口）。

## Testing Decisions

### 接缝

**接缝一（主接缝）：整个 HTTP API 表面。** 拉起真实应用上下文 + Testcontainers 的 Postgres 与 Redis，用真实 HTTP 客户端按外部前端的方式打 `/api/public/...` 与 `/api/admin/...`（含登录、cookie、CSRF token、跨站点路径段），断言只看响应状态码、响应体、以及可观察的副作用（文件是否落盘、留痕是否新增、前台是否突然能读到正文）。存储适配器用临时目录覆盖配置，因此**媒体不为测试另开接缝**：上传走同一条 HTTP 路径，断言落盘文件的相对地址与缩略图存在即可。绝大多数验收规则都必须在这一层被覆盖——这条接缝同时是交付给前端的契约本身，测它等于同时测契约。

**接缝二（必要的窄接缝）：应用时钟 + 发布轮询的入口。** 预约发布有"+2 分钟下限"与"30 秒轮询、错过补发"的规则，若不注入 `Clock` 就只能靠 sleep 或挂真实时间等待来验证，测试会既慢又flaky。因此把"现在几点"收敛成应用级 `Clock` 端口（生产用 UTC 系统时钟，测试向前拨），并把轮询暴露为一个可被直接调用的入口。此接缝只服务于时间与调度，不再往下拆。

明确**不开设**的接缝：不为 Markdown 渲染器单独开单元测试接缝（净化白名单的行为通过"提审→上线→前台读正文"这条链路在黑盒上验证）；不为仓储层单独开接缝（隔离与唯一性由 HTTP 层的跨站点 404 与 409 行为体现）；不为权限判定开接缝（用不同角色的真实登录会话打同一接口来体现）。

### 好测试的定义

只断言外部行为：状态码、响应体字段是否**存在或缺失**、以及业务上可观察的后果；不断言私有方法调用、不断言 SQL、不断言日志内容（除"前缀缺失时保留占位"这类规则确实以日志为交付的一部分外）。每条测试应能用一句业务语言说出它在保护哪条不变式，且当对应 ADR 被推翻时该测试应随之删除而不是被"修好"。

### 必须覆盖的验收清单（十三条）

1. 状态迁移的合法性与非法性：线上侧与内容侧各自的全部合法迁移通过、跨侧的非法组合被拒（含 IN_REVIEW 锁定编辑、WITHDRAWN 必须重新过审、未上线 APPROVED 无 withdraw、软删需先撤、REJECTED 编辑回 DRAFT）。
2. 自审自批被硬拒（同一账号既是提交者又是审核者）。
3. Approve 即发布，且带预约时间时不立即发布；`publishAt <= now` 在恢复后补发；**并发调用轮询入口时只发布一次**（用两个并行调用在同一上下文内断言，不依赖多进程）。
4. 到期时站点已停用 → 预约作废且留痕存在；若撤回或软删与轮询并发造成残留预约被轮询观察到，也必须作废且留痕；正常撤回本身在同一事务中清除预约。
5. 可见性遮蔽：SUBSCRIBED 文章对匿名者响应中**不含正文任何形态**（HTML 与 Markdown 都不得出现），且该访问不增加阅读数；FREE 文章返回正文且阅读数 +1。
6. 媒体：上传生成缩略图（真图 fixture）、伪装成 mp4 的文件被文件头校验拒绝、超上限中止且无半成品残留、被引用的媒体禁止删除、前缀未配置时正文保留 `media://` 占位。
7. 跨站点隔离：A 站点的 slug/标签/栏目/文章在 B 站点视角下不可见，越权访问返回 404 而非 403；缓存 key 含站点（两个站点配置互不串）。
8. 乐观锁 409：两人改同一 Revision、两人同时审同一 Revision、编辑与审核并发、撤回与预约生效并发时，后者失败或产生确定性业务结果并带版本信息。
9. 标签：大小写与空白归一后复用同一实体、超上限报错且不截断、有引用禁止物理删除、合并后引用全部转移。
10. 已发布文章无感更新：保存已发布文章的下一版后，前台继续返回旧的全部字段；审核队列同时返回旧 PublishedVersion、新 Revision 和发布场景；审核立即通过后一次性替换全部线上字段。
11. 更新差异与预约：差异接口返回首次发布的新增字段、正文 LF 行级差异、字段级差异、标签增删和双方版本号；已发布文章更新预约期间前台只见旧版本，作废预约保留内容并回到 DRAFT，到期只替换一次。
12. 已发布文章首次上线后修改 slug 返回 `PUBLISHED_ARTICLE_SLUG_IMMUTABLE`；撤回更新保留未发布内容但清除审核资格；删除规则、历史 Revision 权限、跨站点访问和匿名前台访问符合规格。
13. Flyway：在全新空库上从零可重复执行；`ddl-auto=none` 下应用不建表。

额外两条由本轮新增（应作为同等强度的验收）：配置变更留痕与审核留痕的**只增不改**；`SUPER_ADMIN` bootstrap 缺失环境变量时应用**拒绝启动**。

### 既有先例

本仓库目前只有一个 `@SpringBootTest` 上下文加载测试（`CmsServerApplicationTests`），且其配置依赖可达的数据库；测试风格先例应参照相邻脚手架里"真实上下文 + 真数据库 + HTTP 层断言"的写法，不引入 MockMvc 与 mock 仓储的混合风格（避免实现细节耦合）。种子演示数据只挂在 `dev` profile（一个超管、两个站点、每站两栏目五文章三标签），测试不依赖它、自带最小前置。

## Out of Scope

读者侧：读者账号与注册登录、订阅关系与支付、订阅判定真实实现（端口存在但恒返回无权利）、评论与回复、点赞、读者个人主页与作者署名页、防刷与访客标识（cookie/IP 指纹均不做）。

内容侧：全文搜索（只做栏目/标签/状态/标题模糊的分页列表）、多语言与国际化、定时周期发布（cron 语义）与日历视图、完整 Revision/PublishedVersion 历史浏览、任意历史版本对比与回滚、差异永久快照、草稿自动保存与离线编辑、并发编辑自动合并、`301` 与 slug 历史、内容回收站视图、RSS 与 sitemap。

站点侧：主题样式（颜色/字体/间距）、页面模板与自定义页面（首页之外的页面由前端固定路由）、菜单独立实体（导航由栏目生成）、多套页面版式、站点数量配额、站点物理删除、媒体内容哈希去重、孤儿文件清理、站点媒体配额、对象存储实现与 presigned 直传、媒体访问签名与鉴权、图片转码/水印/EXIF 处理、音频与视频的缩略图或首帧。

平台侧：自定义角色与角色到权限映射的站点级漂移、自定义权限点、单点登录与外部身份提供方、细粒度字段级权限、数据导出与备份界面、统计看板与趋势图、热门内容榜、邮件与短信通道（含密码自助找回）、后台操作日志的可视化界面（仅提供查询接口）。

## Further Notes

- 相关 ADR：`docs/adr/0001`（同库多站点）、`0002`（审核通过即发布，含超管可自我扩权的后果）、`0003`（Markdown 与 HTML 双存，含全库重渲染任务）、`0004`（平台超管独立于站点）、`0005`（媒体由 nginx 直出 + 前缀拼接 + 占位替换）、`0006`（预约发布用 UTC 瞬时 + 轮询 + 错过补发）、`0015`（已发布文章通过 Revision 无感更新）。
- 新增工单 `.scratch/cms/issues/16-published-article-revision-updates.md`，承载多 Revision、已发布文章编辑、结构化差异、预约更新、slug 固定和迁移验收。
- 三条**刻意的运维风险**，不是缺陷，别在后续被“顺手修掉”：媒体文件对所有知道 URL 的人永久可取（含未发布与已撤回内容的配图）；未配置前缀时前台保留媒体占位并可能显示裂图；已发布文章 slug 不可变更。
- 一处需求原文的矛盾已被设计消解：需求写"site manager 可以发布文章"，而流程里发布由审核通过触发，因此 ADMIN 不持 approve/reject、只持 withdraw 作为应急手段；这条依赖"审核即发布"的 ADR-0002。
- 实现顺序建议（非承诺）：Flyway 与 Site/StaffAccount/Membership/RBAC 骨架 → 登录与会话 → 站点配置与栏目 → 文章与 Revision 及两份状态 → 审核与发布（含 Approve 触发）→ 预约轮询与 Clock → 公开接口与遮蔽 → 媒体与 nginx 协作 → 首页版式与缓存。每步都以"能在 HTTP 接缝上验收"为完成判据。
- 两个环境前置由用户处理：占 5432 的 `cms-pg-test`（零表）与占 6379 的 `spring-authorization-server-71-redis-1` 需先停止，端口交给本仓库的 dev compose。另外 `spring-boot-starter-flyway:4.1.2` 与 Thumbnailator 不在本地 Gradle 缓存中，首次构建需联网（Maven Central 已验证可达）。
- 本 spec 已发布为本地跟踪器条目：15 张工单位于 `.scratch/cms/issues/`，按依赖序编号（01→15），每张的 Blocked by 指向前置工单编号，状态均为 `ready-for-agent`。
