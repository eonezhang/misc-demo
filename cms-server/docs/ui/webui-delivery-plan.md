# CMS-Server Web UI 全套交付说明与实操指南

本项目已为 `cms-server` 完整构建了面向读者的 **前台内容门户 (`mock-ui/frontend-ui`)** 与面向运维及编辑团队的 **后台管理系统 (`mock-ui/admin-ui`)**，两者均基于 **React 19 + TypeScript + Vite + Tailwind CSS** 打造，深度对接并直连后端的真实 RESTful API 与 Redis Cookie Session 架构。

---

## 1. 系统架构与技术栈

```mermaid
flowchart TB
    subgraph Browsers["Web 前端界面"]
        FrontUI["mock-ui/frontend-ui (Port 5173)<br/>读者前台 · 人文生活志"]
        AdminUI["mock-ui/admin-ui (Port 5174)<br/>管理后台 · 站点治理与编辑审校"]
    end

    subgraph ReverseProxy["Vite Dev Server 本地透明代理"]
        Proxy1["/api/* -> http://localhost:8080"]
        Proxy2["/uploads/* -> http://localhost:8081"]
    end

    subgraph Backend["cms-server (Java 25 + Spring Boot 4.1.x)"]
        PublicAPI["/api/public/*<br/>首页版式 / 栏目 / 文章直出 / 订阅守卫"]
        AdminAPI["/api/admin/*<br/>登录登出 / 状态流转 / 审核队列 / RBAC / 留痕审计"]
    end

    subgraph Storage["基础设施容器 (Docker Compose)"]
        Postgres[("PostgreSQL 17 (Port 5432)<br/>Flyway 权威模式驱动")]
        Redis[("Redis 7 (Port 6379)<br/>Spring Session Cookie 凭据")]
        Nginx["Nginx (Port 8081)<br/>静态媒体与原图/缩略图直出"]
    end

    FrontUI --> Proxy1
    FrontUI --> Proxy2
    AdminUI --> Proxy1
    AdminUI --> Proxy2

    Proxy1 --> Backend
    Proxy2 --> Nginx

    Backend --> Postgres
    Backend --> Redis
    Nginx -->|挂载共享存储 ./var/uploads| Storage
```

---

## 2. 后端核心增强

1. **会话注销能力 (`POST /api/admin/logout`)**：
   - 在 [`AuthenticatedSessionWriter`](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/security/AuthenticatedSessionWriter.java) 与 [`StaffSessionLogin`](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/security/StaffSessionLogin.java) 中实现安全终止逻辑，清除 Redis 会话键及 HttpOnly Cookie；
   - 在 [`AdminLoginController`](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/staff/interfaces/AdminLoginController.java) 暴露接口；
   - 编写全链路契约测试 [`AdminLoginSessionApiTest`](file:///home/z004mp7d/cms-server/src/test/java/cn/tripcrm/cms/server/staff/AdminLoginSessionApiTest.java) 验证登出后立即拒绝未授权操作，回归测试通过。
2. **丰富且真实的开发演示数据种子 (`DevShowcaseDataSeeder`)**：
   - 随 `--spring.profiles.active=dev` 自动运行，在 `cms_dev` 数据库中生成了高保真的人文生活杂志站点 **「花田日和 (`huatian`)」**；
   - 覆盖文章全部 **7 种生命周期组合**（`PUBLISHED+FREE`、`PUBLISHED+SUBSCRIBED` 知识付费/会员专享、`NOT_PUBLISHED+IN_REVIEW` 待审、`NOT_PUBLISHED+DRAFT` 草稿、`NOT_PUBLISHED+REJECTED` 驳回附带理由、`NOT_PUBLISHED+APPROVED` 计划排期、`WITHDRAWN` 下线）；
   - 生成 6 组附带渐变底图及 `-thumb.jpg` 缩略图的真实 JPEG 媒体文件；
   - 构建多级栏目树、标签词表与首页定制版式（Hero 头条、栏目推荐组、网格流）。

---

## 3. 前端应用特性与功能清单

### 3.1 读者前台 (`mock-ui/frontend-ui` - Port 5173)

- **多站点自由切换**：支持在 `huatian`（花田日和）、`demo-news`（城市观察）、`demo-travel`（慢行地图）等站点间一键无缝切换；
- **动态首页版式直出**：
  - 自动渲染后端的 `modules` 版式结构（`HERO` 焦点图、`COLUMN_SPOTLIGHT` 栏目推荐、`GRID` 网格流）；
  - 保留雅致的人文杂志排版，支持响应式布局；
- **文章列表与多维检索**：
  - 按所属栏目树筛选（自动折叠与高亮二级栏目）；
  - 按标签快速过滤与分页；
- **文章详情与订阅门禁 (Paywall)**：
  - 完整渲染 Markdown / HTML 排版与正文插图；
  - 针对 `accessPolicy === 'SUBSCRIBED'` 的付费专享文章，读者端展示精致的订阅阻断墙（支持模拟“一键解锁订阅”体验受保护内容）。

### 3.2 后台管理系统 (`mock-ui/admin-ui` - Port 5174)

- **预置多角色快捷免密/一键登录**：
  - 登录页提供 **平台超管 (`superadmin`)**、**站点管理员 (`demo-admin`)**、**审校编辑 (`demo-auditor`)**、**普通创作者 (`demo-editor`)** 4 个角色的快速填充卡片；
- **全生命周期文章治理与撰写**：
  - 复用 `AdminArticleReviewController#queue` 队列，按 `DRAFT`、`IN_REVIEW`、`REJECTED`、`APPROVED` 多状态标签页分页浏览；
  - **沉浸式创作编辑器**：支持 Slug 自定义、独立导读摘要（计字器）、两级栏目归属、标签快捷挂载、封面图选择、SEO 矩阵（标题/描述/关键字/分享图）、Markdown 实时双向排版预览；
  - **提审与撤回**：支持起草送审与待审撤回；
- **审校流转与历史追溯**：
  - 审校队列提供单篇即时审核（批准通过、指定排期发布、驳回并填写原因）；
  - 完整查阅文章的历次版本快照（Revision History）与审校意见流水（Review Records）；
- **媒体素材库与选择器**：
  - 原生支持拖拽上传图片/音视频；
  - 缩略图网格与列表切换、类型过滤（图片/音频/视频）、尺寸与字节元数据展示、媒体删除；
  - 在文章编辑时可直接唤起模态弹窗检索复用素材；
- **栏目与分类树**：两级栏目上下级归属维护、排序权重微调、SEO 设置；
- **标签治理中心**：开放词表归一化标识、重命名同步、同义词合并转移、引用完整性物理删除保护；
- **可视化首页版式编排器**：支持模块上移、下移、删除，快速配置焦点头条、栏目聚焦与网格卡片流，直连乐观锁版本更新；
- **站点基础配置与变更留痕**：ICP 备案、版权声明、SEO 默认关键词、时区等 12 项配置抽屉式留痕追踪；
- **平台级独占治理 (SUPER_ADMIN 专享)**：
  - **站点治理**：全平台站点列表、创建新站点、停用/启用站点；
  - **站点成员**：跨站点员工角色分配（EDITOR / AUDITOR / ADMIN）；
  - **员工主体库**：平台统一认证账号创建、停用、重置密码；
  - **全局角色权限矩阵 (RBAC)**：直观配置三大内置角色的最小功能权限码，平台级独占特权硬约束锁定保护；
  - **安全审计日志**：跨站点多维条件检索（操作员、事件类型、站点、客户端 IP、发生时间）及分页追踪。

---

## 4. 快速实操与启动指南

### 步骤 1：确认基础设施运行
```bash
# 启动本地开发所需的 PostgreSQL、Redis 与 Nginx 媒体服务
docker compose up -d

# 检查容器状态（5432、6379、8081）
docker compose ps
```

### 步骤 2：启动后端服务 (Spring Boot)
```bash
# 使用本地开发配置启动（自动执行 Flyway 迁移并灌入华丽演示数据）
./gradlew bootRun --args='--spring.profiles.active=dev'
```
*API 服务端口：`http://localhost:8080`，OpenAPI 文档位于 `http://localhost:8080/swagger-ui.html`*

### 步骤 3：启动前端读者门户 (frontend-ui)
```bash
cd mock-ui/frontend-ui
pnpm dev
```
*访问地址：`http://localhost:5173`*

### 步骤 4：启动后台管理系统 (admin-ui)
```bash
cd mock-ui/admin-ui
pnpm dev
```
*访问地址：`http://localhost:5174`*

### 步骤 5：体验全流程
1. 打开 `http://localhost:5174`，点击 **「站点管理员 (demo-admin)」** 或 **「平台超管 (superadmin)」** 一键填入凭证并登录；
2. 在 **「文章草稿与内容库」** 查看预置的 14 篇文章，点击 **「撰写新文章」** 体验 Markdown 排版与媒体素材选择；
3. 将文章提交审核后，使用 **「审校编辑 (demo-auditor)」** 登录审批；
4. 打开 `http://localhost:5173` 读者前台，在右上角切换站点，实时查看发布的文章、首页版式与会员订阅门禁！
