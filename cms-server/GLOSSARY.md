# CMS (TripCRM 站点内容与配置系统)

管理一个站点的站点配置与内容（文章、标签、媒体），并向外部消费者提供只读的站点前台数据与受控的后台管理能力。

## Language

### 参与者

**StaffAccount**:
后台账号，全局唯一（登录名不随站点重复），只能进入后台，不能作为读者身份出现在站点前台；其在某个站点的权力来自该站点的成员关系。
_Avoid_: user, site manager, site admin, 管理员账号

**Site**:
一个独立的前台站点及其全部内容的归属单位；一个部署内可以有多个站点，站点之间内容互不可见。
_Avoid_: tenant, blog, portal, organization

**SiteMembership**:
一个后台账号与一个站点之间的关系；该账号可以在这个站点拥有零个或多个角色，也可以在不同站点拥有不同角色。
_Avoid_: member, assignment, grant

**SuperAdmin**:
不属于任何站点的平台级账号，负责创建站点、创建账号并把账号纳入站点，也可管理站点角色和恢复站点权限。
_Avoid_: root, sysadmin, owner

**Role**:
在某个站点内生效的一组权限的命名；每个站点拥有内置角色 EDITOR、AUDITOR、ADMIN，也可以拥有自定义角色。
_Avoid_: permission, authority, group

**Permission**:
系统中可被授予的最小操作单位（如提审、审核、撤回、维护配置）；账号在站点内的有效权限是其本站角色权限的并集。
_Avoid_: privilege, right, action

**Visitor**:
站点前台的匿名读者，没有任何账号，也没有任何访问权利。
_Avoid_: guest, anonymous user

**Subscriber**:
对某篇受保护文章拥有访问权利的读者身份。本期该身份如何取得（注册、名单、外部系统）不在范围内。
_Avoid_: member, VIP, reader

### 内容

**SiteConfig**:
站点级的配置内容，与具体文章无关，决定站点如何被组织和呈现。
_Avoid_: settings, options, preferences

**Article**:
一篇文章的聚合根，拥有稳定身份与永久链接，并区分线上事实与编辑审核中的版本。其对外可见内容来自当前 `PublishedVersion`，待审修改由独立 `Revision` 承载。
_Avoid_: post, news, document, content

**CoverImage**:
文章在列表与分享场景里代表它的那张图，可以没有；它不进入正文，也不等同于正文里的任何一张配图。
_Avoid_: thumbnail, header image, banner

**Summary**:
文章的一段自述摘要，独立于正文存在，永远对所有人可见。
_Avoid_: abstract, description, excerpt

**Body**:
文章的主体内容，与 Summary 分离；是否对 Visitor 可见由 AccessPolicy 决定。
_Avoid_: content, main text, detail

**Preview**:
未获得访问权利的读者能看到的那部分文章。

**AccessPolicy**:
文章 Revision 的可见性策略：FREE（正文对所有人开放）或 SUBSCRIBED（正文仅 Subscriber 开放）；审核生效后随 PublishedVersion 一起切换。
_Avoid_: paywall, premium, visibility

**Tag**:
贴在文章上的主题标记，用于站点前台的归类与检索。
_Avoid_: label, category

**Topic**:
站点内一个拥有独立永久链接的页面；其线上状态与编辑审核状态分离，公开内容来自当前 PublishedTopicVersion。
_Avoid_: tag, column, article collection, homepage layout

**TopicRevision**:
专题某一轮编辑与审核的完整页面记录；同一时间至多一份活动 TopicRevision，待审时不可编辑，修改不会自动改变线上页面。
_Avoid_: live page, draft status

**PublishedTopicVersion**:
一次审核通过时冻结并在发布时生效的专题线上页面；后续编辑不影响它。
_Avoid_: revision pointer, live draft

**ContentBlock**:
专题中具有稳定定位标识的一类受约束内容块，可为主视觉、富文本、媒体、文章列表、推广卡或行动按钮组。
_Avoid_: widget, arbitrary HTML, nested layout

**Section**:
专题中按单栏或双栏容纳至多两个 ContentBlock 的有序布局单元；Section 不可嵌套。
_Avoid_: column, free canvas, container tree

**TopicLink**:
专题内经允许规则校验的站内文章、站内专题、外部网页或页内锚点跳转。
_Avoid_: action script, arbitrary URL

**PromotionCard**:
专题内由运营维护的标题、图片、说明、可选展示价格文案与跳转，不代表实时商品信息。
_Avoid_: product, price quote, inventory

**Column**:
站点结构中的一个栏目/频道，是文章在站点信息架构中的归属位置；每篇文章恰好归属一个栏目，栏目树最多两层。
_Avoid_: section, channel, category

### 生命周期

**PublicationState**:
一篇文章的**线上**事实：未上线、已上线、已撤回。它不因编辑动作而改变。
_Avoid_: draft status, article status

**ReviewState**:
某一份内容的审核阶段：草稿、待审、被打回、已通过。通过的内容才能成为线上版本。
_Avoid_: publication state, workflow step

**Submit for Review**:
EDITOR 把 DRAFT 或 REJECTED 交给 AUDITOR 的动作。
_Avoid_: send, upload

**Withdraw Submission**:
EDITOR 在待审期间把自己的内容退回草稿的动作；不产生任何审核结论，也不等同于文章撤回。
_Avoid_: cancel, revoke, unpublish

**Approve**:
AUDITOR 认可一篇文章可以上线的动作；被认可即意味着已发布。
_Avoid_: accept, pass

**Reject**:
AUDITOR 打回一篇文章的动作，必须附带理由。
_Avoid_: decline, refuse, deny

**Publish**:
文章进入线上可见状态的结果；本期它由 Approve 触发（立即或按预约时间），而非独立的人工动作。
_Avoid_: release, go live

**ScheduledPublication**:
审核通过时约定一个未来的发布时间，到期才生效；在生效前它可以被反悔作废。时间以 UTC 瞬时保存，站点时区只影响录入与展示，改时区不改变触发时刻。
_Avoid_: auto publish, timer, cron

**Withdraw**:
让已发布文章退出线上可见状态的动作，由拥有撤回权限的人执行，内容本身保留。
_Avoid_: unpublish, delete, offline

**Revision**:
一篇文章某一次编辑任务的内容记录，包含待审核的标题、摘要、正文、栏目、标签、封面、访问策略与 SEO 字段；草稿或被打回后可继续修改，提审后锁定，通过后不可修改。文章可保留多份历史 Revision，但同一时间最多一份活动 Revision。
_Avoid_: draft copy, working copy, version history

**Active Revision**:
一篇文章当前正在编辑、审核或等待预约生效的那一份 Revision；每篇文章同时最多只有一份。它未成为 PublishedVersion 前，所有修改都不会进入公开内容。
_Avoid_: pending version, draft status

**PublishedVersion**:
当前对站点前台生效的那一份文章内容；一次审核通过或预约生效会用它替换旧的那一份。
_Avoid_: live copy, current content

**Review Queue**:
按提交时间排列的本站待审内容集合；审核人在其中逐项认可或打回。
_Avoid_: inbox, worklist, pending list

**ReviewRecord**:
一次审核或发布流程动作的留痕：关联哪一份 Revision、谁在何时操作、结论（认可、打回、撤回、发布、预约作废）、理由、发布场景，以及被审那次提交的说明快照。只增不改；不保证永久保存当时的差异展示。
_Avoid_: comment, note, log

专题相关流程沿用 Article 的 PublicationState、ReviewState、ScheduledPublication、Withdraw、Review Queue 与 ReviewRecord 含义；TopicRevision 与 PublishedTopicVersion 区分专题的编辑记录和线上页面。

**SiteConfigChange**:
一次站点配置变更的留痕：哪个键、旧值、新值、谁改的、何时。只增不改。
_Avoid_: config log, settings history

**HomepageLayout**:
一个站点的那唯一一套首页版式：按顺序排列的 HomepageModule 列表；每个站点至多一套，带乐观锁版本与变更留痕。
_Avoid_: homepage config, page template, widget list

**HomepageModule**:
首页版式里的一个内容块，由站点配置按顺序编排，决定首页某一屏展示哪些文章。
_Avoid_: widget, block, section, banner

**ViewCount**:
一篇文章被读者读到正文的累计次数；只有看到正文才算一次，仅拿到摘要不算。
_Avoid_: pageview, PV, traffic, impression

**MediaAsset**:
通过媒体模块上传并由存储抽象托管的一个文件（图片、视频或音频），可被文章正文引用。
_Avoid_: file, upload, attachment, resource
