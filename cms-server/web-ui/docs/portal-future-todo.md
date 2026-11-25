# Visitor 读者门户后续增强 TODO

## 范围说明

本期架构深化只把以下 CMS 核心内容闭环接入真实公开 HTTP 接口：

- 首页 `HomepageLayout` / `HomepageModule`
- 已发布 `Article` 列表与详情
- 搜索、`Column` 分类、`Tag` 聚合、按月归档
- 公开 `SiteConfig` 与导航
- `Visitor` 的 404 / 空态 / `SUBSCRIBED` 遮蔽态

以下内容仍是原型或显式演示适配器，不进入本期真实后端数据闭环。静态演示数据只允许位于 `apps/frontend-ui/src/entities/content/model/demoData.ts`；核心内容页禁止导入其中的 `SHOWCASE_ARTICLES`、`HERO_FEATURED_ARTICLE`、`CAROUSEL_SLIDES` 或 `TOPICS`。

## 待实现清单

### 读者身份与 Subscriber

- [ ] `Subscriber` 的身份取得方式与生命周期（注册、邀请、名单同步或外部系统）
- [ ] `Visitor` 登录 / 注册 / 登出 / 密码找回；当前 `/login`、`/register`、`/forgot` 仍是原型
- [ ] `Subscriber` 状态从后端注入详情接口后，解除 `SUBSCRIBED` 的 Preview 而不是前端猜测
- [ ] `/subscribe` 的订阅计划、支付或审批流程；当前订阅页为静态表单
- [ ] 受保护 `Article` 的权利校验、会话策略、缓存与 CDN 变体

### 个人中心与互动

- [ ] 账户页 `/account` 的真实个人资料、收藏夹、阅读历史与偏好持久化
- [ ] 点赞 / “有帮助”计数与幂等提交
- [ ] 收藏与取消收藏的服务端状态、并发语义与跨站点归属
- [ ] 分享统计、文章反馈与举报（若后续产品需求确认）
- [ ] 订阅主题、栏目、作者或 `Tag` 的通知偏好

### 作者与内容关系

- [ ] 独立 `Author` 领域、公开作者档案与按作者筛选；当前 `AUTHORS` 只属于演示适配器
- [ ] `Article` 详情返回真实作者身份后，恢复作者署名与作者页
- [ ] 作者头像、简介、文章数、读者数与点赞数的真实聚合口径
- [ ] `Column` 描述、配色、文章数、两级树统计；当前 `/columns` 的 `COLUMNS` 仍是原型

### 公开聚合能力

- [ ] 公开 `Tag` 词表 / 计数接口；本期标签云只从已加载的公开 `Article` 列表聚合
- [ ] 公开列表超过 50 项时的完整分页聚合（搜索、标签、归档不得只停在首屏 50 项）
- [ ] 标签页改用公开 `tagSlug` 服务端筛选，而不是仅对已加载结果做客户端过滤
- [ ] 站点全局全文检索排名、跨字段高亮与相关度排序；当前仅后端标题片段搜索 + 客户端整理
- [ ] 公开归档专用分页接口，避免客户端拉取全部文章再分组
- [ ] 首页更多模块类型与模块级自定义呈现参数

### 静态信息与表单

- [ ] `/about` 的 CMS 化静态页面内容与版本审核
- [ ] `/legal` 的隐私政策、服务条款与生效版本
- [ ] `/contact` 表单提交、限流、垃圾防护、收件人与响应结果
- [ ] `/sitemap` 页面使用真实公开数据；SSR/ISR/XML sitemap 另按 `docs/next-portal-plan.md` 实施

### SEO 与渲染架构

- [ ] 按既有计划新增 Next.js / SSR 门户、metadata、JSON-LD、XML sitemap、robots 与 ISR（见 `docs/next-portal-plan.md`）
- [ ] ISR 下 `ViewCount` 的精确统计端点与 CDN / 缓存语义
- [ ] 社交分享图、canonical URL、站点域名映射与多域名部署验证

### 评论与运营

- [ ] 文章评论、审核、通知与反垃圾策略
- [ ] Newsletter / 邮件订阅与退订合规
- [ ] 热度 / 推荐算法、人工置顶与运营看板
- [ ] A/B 实验、事件埋点与隐私同意管理

## 演示适配器退出条件

只有同时满足下列条件，才可删除对应原型页面或 `demoData.ts` 中的数据：

- 对应领域与 HTTP 契约已在 `GLOSSARY.md` 与 ADR 中确认；
- 后端公开接口具备跨站点隔离、分页与 `ProblemDetail` 语义；
- 前端页面只读取 RTK Query `currentData`，错误、空态与 404 不回退静态内容；
- 自动化测试覆盖权限、遮蔽、站点切换与空响应。
