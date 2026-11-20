# `cms-server` Web UI（`admin-ui` & `frontend-ui`）最终实施计划

## 已锁定的设计决策

根据您的确认，本计划锁定以下四项核心决策：
1. **技术栈**：采用 **React 19 + TypeScript + Vite + Tailwind CSS** 构建 [mock-ui/admin-ui](file:///home/z004mp7d/cms-server/mock-ui/admin-ui) 与 [mock-ui/frontend-ui](file:///home/z004mp7d/cms-server/mock-ui/frontend-ui)。
2. **数据源与数据库 Mock 数据**：前端直接连接 `cms-server` 真实后端接口，并在后端新增 `DevShowcaseDataSeeder`（同时向当前运行的 `cms_dev` 数据库与 `./var/uploads` 写入全状态、多站点、带真实缩略图与首页版式的丰富 Mock 数据，且保持原有 [`DevSeedTest`](file:///home/z004mp7d/cms-server/src/test/java/cn/tripcrm/cms/server/common/DevSeedTest.java) 契约不变）。
3. **新增登出接口**：在 [`AdminLoginController`](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/staff/interfaces/AdminLoginController.java) 新增 `POST /api/admin/logout`，销毁 Redis Session 并清理安全上下文，同时在 [`AdminLoginSessionApiTest`](file:///home/z004mp7d/cms-server/src/test/java/cn/tripcrm/cms/server/staff/AdminLoginSessionApiTest.java) 补充端到端 HTTP Seam 测试。
4. **复用现有队列接口**：后台文章列表直接复用 [`AdminArticleReviewController#queue`](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/article/interfaces/AdminArticleReviewController.java#L140)（`GET /api/admin/sites/{siteCode}/review-queue?status=DRAFT|IN_REVIEW|REJECTED|APPROVED`）。

---

## Proposed Changes

### 组件一：后端登出接口与全场景数据库 Mock 数据（`cms-server`）

#### [MODIFY] [AuthenticatedSessionWriter.java](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/security/AuthenticatedSessionWriter.java) & [AuthenticatedSessionEstablisher.java](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/security/AuthenticatedSessionEstablisher.java)
扩展出站会话端口，增加 `terminate(HttpServletRequest request, HttpServletResponse response)` 方法：
```java
@Override
public void terminate(HttpServletRequest request, HttpServletResponse response) {
	SecurityContextHolder.clearContext();
	securityContextRepository.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
	HttpSession session = request.getSession(false);
	if (session != null) {
		session.invalidate();
	}
}
```

#### [MODIFY] [StaffSessionLogin.java](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/security/StaffSessionLogin.java) & [AdminLoginController.java](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/staff/interfaces/AdminLoginController.java)
新增 `POST /api/admin/logout` 端点（受 Session 与 CSRF 保护）：
```java
@Operation(summary = "员工登出", description = "销毁当前 Redis 会话并清除登录态。需携带有效会话与 CSRF Token。")
@SecurityRequirement(name = "SessionAuth")
@SecurityRequirement(name = "CsrfToken")
@PostMapping("/api/admin/logout")
public ResponseEntity<Void> logout(@Parameter(hidden = true) HttpServletRequest request,
		@Parameter(hidden = true) HttpServletResponse response) {
	staffSessionLogin.logout(request, response);
	return ResponseEntity.noContent().build();
}
```

#### [NEW] [DevShowcaseDataSeeder.java](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/seed/DevShowcaseDataSeeder.java) & [MODIFY] [DevDataSeedRunner.java](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/seed/DevDataSeedRunner.java)
在不改动 [`DevDataSeeder#seed()`](file:///home/z004mp7d/cms-server/src/main/java/cn/tripcrm/cms/server/common/seed/DevDataSeeder.java#L109) 返回值（确保 [`DevSeedTest`](file:///home/z004mp7d/cms-server/src/test/java/cn/tripcrm/cms/server/common/DevSeedTest.java) 100% 通过）的前提下，在 `dev` profile 启动时幂等灌入完整的全场景数据库 Mock 数据：
1. **补齐四角色演示账号**（密码统一为 `DevDemoPassword123`，超管为 `DevSuperAdmin123`）：
   - `superadmin`：平台超管（`SUPER_ADMIN`）
   - `demo-admin`：站点管理员（在所有演示站点持有 `ADMIN` 角色，填补原种子缺少 `ADMIN` 账号的空白）
   - `demo-editor`：站点编辑（在所有演示站点持有 `EDITOR` 角色）
   - `demo-auditor`：站点审核人（在所有演示站点持有 `AUDITOR` 角色）
2. **新增主推人文生活站点 `huatian`（「花田日和」）并完善 `demo-news` / `demo-travel`**：
   - **完整 12 项 `SiteConfig`**：设置 `siteName`、`tagline`、`logoMediaId`、`icpNumber`、`contactEmail`、`footerText`、`defaultKeywords`、`timezone`、`maxTagsPerArticle`、`summaryMaxLength`、`mediaAccessPrefix`、`sitePublicBaseUrl`，并产生真实的 `SiteConfigChange` 变更留痕。
   - **两层 `Column` 栏目树**：
     - `garden`（花园时光） ➔ 子栏目 `balcony`（阳台种植）、`seasons`（四季花事）
     - `slow-life`（慢生活） ➔ 子栏目 `morning`（晨间日常）、`mindful`（静心时刻）
     - `table`（美食与餐桌）
     - `wander`（漫游之地）
   - **多张本地生成的精美主题配图与缩略图（`MediaAsset`）**：自动写入 `./var/uploads` 并交由 `cms-dev-nginx` 直出。
   - **覆盖全部业务状态的 `Article` 与 `ReviewRecord`**：
     - **已上线免费文章（`PUBLISHED` + `APPROVED` + `FREE`）**：多篇带封面图、正文中嵌 `![alt](media://{id})`、表格、引用的长文，带初始阅读数。
     - **已上线需订阅文章（`PUBLISHED` + `APPROVED` + `SUBSCRIBED`）**：2 篇深度专栏文章，供前台直接体验摘要展示与订阅遮蔽墙（Paywall）。
     - **待审核文章（`NOT_PUBLISHED` + `IN_REVIEW`）**：3 篇处于审核队列中的文章，附带作者提审说明，供审核员直接测试通过/打回。
     - **草稿文章（`NOT_PUBLISHED` + `DRAFT`）**：2 篇编辑中草稿（其中 1 篇故意带提审警告，方便演示提审就绪校验）。
     - **被打回文章（`NOT_PUBLISHED` + `REJECTED`）**：1 篇附带审核人打回理由留痕的稿件。
     - **预约发布文章（`NOT_PUBLISHED` + `APPROVED` + 未来 `publishAt`）**：1 篇已排期将在未来发布的文章，供测试「作废预约」。
     - **已撤回文章（`WITHDRAWN`）**：1 篇带有线上撤回理由留痕的文章。
   - **编排完整的首页版式（`HomepageLayout`）**：为 `huatian`、`demo-news`、`demo-travel` 均写入包含 `FEATURED`（带 `bannerArticleId` 横幅主图）、`LATEST`、`COLUMN` 的首页版式数据，使前台首页访问 `/api/public/sites/{siteCode}/homepage` 即刻呈现丰富模块。

#### [MODIFY] [AdminLoginSessionApiTest.java](file:///home/z004mp7d/cms-server/src/test/java/cn/tripcrm/cms/server/staff/AdminLoginSessionApiTest.java)
- 新增 `logoutInvalidatesTheSessionInRedisAndRejectsSubsequentAdminRequests` 测试，验证 `POST /api/admin/logout` 销毁 Redis 会话并使后续 `/api/admin/me` 返回 `401`。

---

### 组件二：站点前台应用（[mock-ui/frontend-ui](file:///home/z004mp7d/cms-server/mock-ui/frontend-ui)）

采用「花田日和」人文杂志视觉设计（`#faf9f4` 暖纸底色、`#263c2d` 深林绿、`#bd826d` 陶土色、`Noto Serif SC` + `Noto Sans SC`），完全匿名无会话。

#### [NEW] 工程配置与基础设施
- `mock-ui/frontend-ui/package.json`（React 19, React Router 7, Tailwind CSS v4, Lucide Icons, TypeScript, Vite）
- `mock-ui/frontend-ui/vite.config.ts`（端口 `5173`；配置 `/api` 代理至 `http://localhost:8080`，`/uploads` 代理至 `http://localhost:8081`）
- `mock-ui/frontend-ui/src/api/client.ts` & `types.ts`：
  - 完整对接 `/api/public/sites/{siteCode}`、`/config`、`/navigation`、`/homepage`、`/articles`、`/tags/{tagSlug}/articles`、`/articles/{slug}`。
  - 自动将本地开发环境的 `https://localhost:8081/uploads/...` 媒体 URL 映射为同源代理路径 `/uploads/...`，确保图片与音视频流在浏览器中零报错加载。

#### [NEW] 页面与组件实现
- `src/components/SiteLayout.tsx`：
  - **多站点切换器**：顶栏支持一键切换 `huatian`（花田日和）、`demo-news`（城市观察）、`demo-travel`（慢行地图）。
  - **两层栏目树导航**：根据 `/navigation` 动态渲染一级栏目与二级子栏目菜单，以及响应式移动端抽屉。
  - **全站搜索栏与动态页脚**：读取 `/config` 渲染站点标语、备案号、联系邮箱与页脚文案。
- `src/pages/HomePage.tsx`：
  - 动态解析 `/homepage` 返回的 `FEATURED`（突出展示 `banner` 横幅封面故事 + 编辑精选列表）、`LATEST`（最新文章卡片流）、`COLUMN`（指定栏目专题块）。
- `src/pages/ArticlesPage.tsx`：
  - 支持按一级/二级栏目（`columnCode`）、标签（`tagSlug`）、标题关键词（`q`）筛选，支持按发布时间（`-publishedAt`）或阅读量（`-views`）排序，支持**杂志卡片视图 / 极简列表视图**切换与分页。
- `src/pages/ArticleDetailPage.tsx`：
  - 动态同步 SEO `title` / `description` / `canonicalUrl`。
  - **免费全文阅读**：精致排版渲染 `bodyHtml`（处理本地开发媒体地址重写，支持图片、视频拖动、表格、引用块），阅读数实时 +1。
  - **订阅专栏遮蔽墙（`SUBSCRIBED`）**：当 `accessPolicy === 'SUBSCRIBED'` 且无 `bodyHtml` 时，完整展示 `summary` 摘要，并在下方呈现极具质感的「订阅后可读（Subscriber Exclusive）」视觉引导卡片。

---

### 组件三：后台管理端应用（[mock-ui/admin-ui](file:///home/z004mp7d/cms-server/mock-ui/admin-ui)）

采用高密度「编辑工作室（Editorial Studio）」设计，严格基于 `GET /api/admin/me` 返回的 `permissions[]` 驱动导航与操作按钮。

#### [NEW] 工程配置与安全通信层
- `mock-ui/admin-ui/package.json` & `vite.config.ts`（端口 `5174`；代理 `/api` -> `http://localhost:8080`，`/uploads` -> `http://localhost:8081`）
- `src/api/adminClient.ts`：
  - 自动从 `document.cookie` 读取 `XSRF-TOKEN` 并在写请求头注入 `X-XSRF-TOKEN`。
  - 统一解析 `application/problem+json`，将后端 `ApiErrorCode`（如乐观锁 `409`、自审自批禁令、引用保护、登录锁定等）转化为清晰的中文 Toast / 弹窗提示。
- `src/context/AuthContext.tsx`：
  - 管理当前登录员工身份、平台级权限、当前选中的 `siteCode` 及该站点下的 `role` 与 `permissions[]`。

#### [NEW] 页面与业务工作流实现
1. **登录页（`src/pages/LoginPage.tsx`）**：
   - 账号密码登录 + 底部**「开发演示账号一键填入」面板**（一键切换 `superadmin` 超管、`demo-admin` 站点管理员、`demo-editor` 编辑、`demo-auditor` 审核员）。
2. **后台主壳层（`src/components/AdminLayout.tsx`）**：
   - 顶栏站点切换器（切换 `huatian` / `demo-news` / `demo-travel`）、当前角色徽章、一键跳转对应前台站点预览、安全退出登录按钮（调用 `POST /api/admin/logout`）。
   - 侧边栏按权限动态展示「工作空间（概览、文章管理、审核队列、栏目管理、媒体库、标签管理）」「站点设置（12 项配置、首页版式、站点成员）」与「平台治理（站点管理、全局账号、角色权限矩阵、安全审计日志）」。
3. **管理概览（`src/pages/DashboardPage.tsx`）**：
   - 汇总展示本站各状态文章统计（待审、草稿、已通过、被打回）、媒体素材总数、最新待办队列与快捷创作入口。
4. **文章管理与编辑器（`src/pages/ArticlesPage.tsx` & `src/pages/ArticleEditorPage.tsx`）**：
   - 复用 `GET /api/admin/sites/{siteCode}/review-queue?status=...` 实现四状态分栏列表（`DRAFT` / `IN_REVIEW` / `REJECTED` / `APPROVED`），同时显示 `PublicationState` 与 `ReviewState` 双状态徽章。
   - **文章全功能编辑器**：
     - 标题、Slug、所属栏目下拉、可见性策略（`FREE` / `SUBSCRIBED`）、摘要字数统计。
     - 开放标签输入器（支持复用已有标签或直接输入新建标签，提示站点标签数上限）。
     - **Markdown 编辑器 + 媒体库选择器弹窗**：一键选取本站图片/音视频并插入 `![alt](media://{id})`、`:::video{{id}}:::`、`:::audio{{id}}:::` 或设为封面图。
     - SEO 设置面板 + 提审警告（`submissionWarnings`）实时检查。
     - 底部动作栏：保存草稿（携带 `expectedVersion`）、提交审核（附说明 `note`）、撤回提审。
5. **审核工作台与发布管理（`src/pages/ReviewQueuePage.tsx` & `src/components/ArticleReviewDrawer.tsx`）**：
   - 展示待审队列与冻结渲染的 `bodyHtml` 预览。
   - **审核裁决**：支持「认可并立即上线」、「认可并预约未来时间上线（`publishAt`）」或「打回（必填理由）」（若当前登录人即作者，自动提示自审自批禁令）。
   - **发布后生命周期操作**：对已上线文章执行「撤回（必填理由）」；对未到期预约文章执行「作废预约」；对未上线/已撤回文章执行「软删除」；完整展示只读的 `ReviewRecord` 审核留痕时间轴。
6. **媒体素材库与上传（`src/pages/MediaLibraryPage.tsx`）**：
   - 支持卡片/列表双视图，支持按媒体类型、文件名 `q`、上传人、日期区间过滤。
   - 支持拖拽/选择文件流式上传（`multipart/form-data`），展示缩略图、一键复制 `media://{id}`、删除未引用媒体（被引用时提示 409 保护）。
7. **栏目、标签、首页版式与站点配置（面向站点 `ADMIN`）**：
   - `src/pages/ColumnsPage.tsx`：两层栏目树增删改、排序与启停。
   - `src/pages/TagsPage.tsx`：标签列表、引用计数、新建、重命名、**合并标签**、停用与删除。
   - `src/pages/HomepageLayoutPage.tsx`：可视化编排 `FEATURED`（勾选精选文章 + 指定横幅主图）、`LATEST`、`COLUMN` 模块顺序与条数。
   - `src/pages/SiteConfigPage.tsx`：12 项站点配置分组编辑 + `SiteConfigChange` 历史留痕抽屉。
8. **平台治理中心（面向 `SUPER_ADMIN`）**：
   - `src/pages/PlatformSitesPage.tsx`：创建新站点、启停站点。
   - `src/pages/PlatformStaffPage.tsx` & `src/pages/SiteMembersPage.tsx`：创建员工账号、停用账号、重置密码、管理各站点成员与角色分配。
   - `src/pages/PlatformRolesPage.tsx`：全局 `EDITOR` / `AUDITOR` / `ADMIN` 角色权限矩阵勾选与保存。
   - `src/pages/PlatformAuditLogsPage.tsx`：跨站点安全审计日志多维筛选查询。

---

## Verification Plan

### Automated Verification
1. 运行后端测试（验证新增的 `/api/admin/logout`、OpenAPI 契约测试及 `DevSeedTest`）：
   ```bash
   ./gradlew test --tests "cn.tripcrm.cms.server.staff.AdminLoginSessionApiTest" --tests "cn.tripcrm.cms.server.common.OpenApiContractApiTest" --tests "cn.tripcrm.cms.server.common.DevSeedTest"
   ```
2. 构建两个前端工程，验证 TypeScript 类型检查与打包零错误：
   ```bash
   cd mock-ui/frontend-ui && pnpm run build
   cd mock-ui/admin-ui && pnpm run build
   ```

### Live Database Seeding & End-to-End Verification
1. 确保 `docker-compose.dev.yml` 容器（PostgreSQL、Redis、Nginx）与 `cms-server`（`dev` profile）运行，使 `DevShowcaseDataSeeder` 将全部 Mock 数据与媒体文件真实写入数据库与 `./var/uploads`。
2. 启动 `frontend-ui`（`5173`）与 `admin-ui`（`5174`），通过真实 HTTP 请求验证前台浏览与后台四角色完整操作闭环。
