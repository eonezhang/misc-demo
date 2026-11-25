# 01: Next.js 应用脚手架、工作区接线、ADR-0016 与开发用 Nginx

**What to build:** 新建独立 Next.js 应用 `@cms/portal-web`，把工作区、构建输出、格式检查与根 TypeScript 引用接到位；编写 ADR-0016；新增仅用于开发验证的通配 Nginx 配置与 compose 服务。本工单只交付可构建的空壳，不接公开 API、不做页面渲染。

**Blocked by:** None (can start immediately)

**Status:** resolved

## 范围

- [ ] 新建 `web-ui/apps/portal-web/`：
  - `package.json`：`name: @cms/portal-web`、`private: true`、`type: module`；脚本 `dev`（`next dev -p 3000`）、`build`（`next build`）、`start`、`typecheck`（`tsc --noEmit`）、`lint`（`oxlint --ignore-pattern .next .`）。本工单不添加 `test` 脚本（02 引入测试时再加）。
  - 依赖：`next`、`react`、`react-dom`、`clsx`、`tailwind-merge`、`lucide-react`、`class-variance-authority`；开发依赖：`typescript`、`@types/node`、`@types/react`、`@types/react-dom`、`tailwindcss`、`@tailwindcss/postcss`、`postcss`。能用 catalog 的全部用 `catalog:`。
  - `next.config.ts`（保持最小，不引入 standalone/typedRoutes 等非必需项）、`postcss.config.mjs`（仅 `@tailwindcss/postcss`）、`tsconfig.json`（严格模式，继承 `../../tsconfig.base.json` 的严格约束，Next 必需项单独补齐）、`next-env.d.ts`。
  - 最小 `app/layout.tsx`（`lang="zh-CN"`，import `./globals.css`）、`app/globals.css`（本工单只 `@import "tailwindcss";`，03 再补令牌）、`app/page.tsx`（`notFound()`，根路径不直接对外）、`app/[siteCode]/page.tsx`（占位文本，不读数据）、`app/not-found.tsx`。
  - 应用内 `.gitignore`：至少忽略 `.next/`（仓库根 `.gitignore` 不覆盖生成物）。
- [ ] 工作区接线（只做最小必要集）：
  - `web-ui/pnpm-workspace.yaml` catalog 增加 `next`（16.4.x）、`@tailwindcss/postcss`、`postcss`。
  - `web-ui/package.json` 增加 `dev:portal-web`（`pnpm --filter @cms/portal-web dev`）；保留现有 `dev:portal`（SPA）。
  - `web-ui/nx.json` 的 `build.outputs` 增加 `{projectRoot}/.next`。
  - `web-ui/.prettierignore` 增加 `.next`。
  - `web-ui/tsconfig.json` 只把 `./apps/portal` 改为 `./apps/portal-web`；`packages/utils`、`packages/component` 两个失效引用不动。
  - 先按 catalog 现有 `typescript: ^7.0.2` 安装并构建。若 Next 16 类型插件与 TS 7 不兼容，只给 portal-web 增加独立命名 catalog（如 `catalogs.typescript-next`，取一个可用的 6.x/5.x 版本），两个 Vite 应用版本不变。不要升级/降级现有应用的 TypeScript。
  - `.npmrc` 的 `only-built-dependencies=esbuild` 先不动；若安装明确报某个原生包被拦截，才把该包加入允许列表并在工单 Comments 记录。
- [ ] `docs/adr/0016-nextjs-seo-portal.md`：`Status: accepted`，中文章节 `## 决策` / `## 后果`，记录：子域名 Host→siteCode 重写与未知 Host 404；ISR 300/600 与 ViewCount 语义退化、公开页不显示阅读数、精确计数需另立公开 API 议题；站点停用后的缓存可见窗口；术语边界（静态 SEO 前台是同一 Site 的公开只读视图，不新增领域概念）；UI 先复制后抽包与令牌复制对 ADR-0014 的局部偏离；Next 仅本应用引入 PostCSS 的例外；dev-only Nginx；`PORTAL_SITE_MAP` 需在构建期存在才能生成站点静态参数。
- [ ] `docker/nginx-portal.conf`（新增）：
  - catch-all `server { listen 80; server_name _; }`；
  - `/api/` → `http://host.docker.internal:38080`，原样路径，透传原始 `Host`；
  - `/uploads/` → `http://cms-dev-nginx:80/`（去掉 `/uploads/` 前缀，与现有 Vite 代理语义一致）；
  - `/` → `http://host.docker.internal:3000`，`proxy_set_header Host $host;`（必须传原始 Host）。
- [ ] `docker-compose.dev.yml` 只新增 `cms-dev-portal-nginx`：`nginx:1.27-alpine`、宿主 `8082:80`、只读挂载上述 conf、`extra_hosts: ["host.docker.internal:host-gateway"]`。不改现有 postgres/redis/nginx 服务、端口、镜像版本与 `docker/nginx.conf`。

## 验收

- [ ] `cd web-ui && pnpm install` 成功，lockfile 更新。
- [ ] `pnpm --filter @cms/portal-web typecheck` 通过。
- [ ] `pnpm --filter @cms/portal-web build` 通过（空壳首页/404 可构建）。
- [ ] `docker compose -f docker-compose.dev.yml config --quiet` 通过；`docker compose -f docker-compose.dev.yml up -d cms-dev-portal-nginx` 能起容器（Next 未启动时访问 502 可接受）。
- [ ] 不改后端、数据库、Domain、公开 API、两个 Vite 应用业务代码。

## Comments

## Comments

- 已新增 `web-ui/apps/portal-web`（Next 16.4.6 + React 19 + Tailwind v4 PostCSS），catalog、`dev:portal-web`、nx build output、`.prettierignore` 与根 tsconfig 引用已接线；`docs/adr/0016-nextjs-seo-portal.md`、`docker/nginx-portal.conf` 与 `cms-dev-portal-nginx`（8082）已落地。
- TypeScript 7.0.2 与 Next 16.4.6 兼容，未启用 fallback catalog；`.npmrc` 未改。
- 验证：`pnpm install`、`pnpm --filter @cms/portal-web typecheck`、`build`、`docker compose -f docker-compose.dev.yml config --quiet` 均通过；容器可启动（Next 未起时 502 已接受）。两个 Vite 应用的完整构建回归在 07 完成。
