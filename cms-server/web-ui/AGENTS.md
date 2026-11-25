# AGENTS.md — web-ui

pnpm 工作区包含两套 Vite SPA 与两个共享 UI 包（React 19、TypeScript、Tailwind CSS v4、lucide-react）：
- `apps/frontend-ui` (:5173): Visitor 读者门户。
- `apps/admin-ui` (:5174): StaffAccount 后台控制台。
- `packages/components`: 双端共享基础控件的唯一实现。
- `packages/ui`: 双端共享 `ErrorBoundary`、`LoadingState` 等横切 UI 的唯一实现。

## Code rules
Read `../docs/coding-rule/react.md` before writing frontend code. How both apps apply it:
- **Shared UI**: 业务端只通过 FSD 公共出口消费 `@cms/components` 与 `@cms/ui`；不得在 app 内重建同名 primitive、ErrorBoundary 或 LoadingState。
- **Design System & UI Rules**: When the task involves design, UI components, layout, styling, design tokens, themes, or accessibility, MUST read and strictly adhere to `admin-ui/DESIGN.md (or frontend-ui/DESIGN.md)` as the authoritative design contract.
- **Shared theme**: `apps/theme-tokens.css` 是双端共享令牌 SSOT，`apps/theme.css` 是亮暗主题映射 SSOT；子应用只允许在实际 `src/styles/index.css` 中做有限的端级密度变量覆写与业务排版，不得再建立平行 `tokens.css` / `theme.css`。
- **FSD layers** under `src/`: `app` → `pages` → `widgets` → `features` → `entities` → `shared`; import only downward, never across slices of the same layer, and only through a slice's `index.ts`. Relative imports (no path alias).
- **Server state = RTK Query.** One `baseApi` per app in `shared/api` (admin: `/api/admin`, CSRF + credentials, errors normalized to `ApiError`); endpoints are injected per slice (`entities/<x>/api`, or `pages/<x>/api` when only one page uses them). Writes invalidate cache tags instead of refetching by hand.
- **Client state = slices** (current site, persisted via listener middleware). Purely visual state stays local to the component.
- **Container / Presenter**: `XxxPage.tsx` wires hooks and handlers; `XxxView.tsx` renders from props and never calls data hooks.
- Site-scoped queries read `currentData`, so switching sites never shows the previous site's data.
- Route-level `ErrorBoundary` (reset on path change) + `Suspense` around lazily loaded pages.

## Commands
Run inside `web-ui/apps/frontend-ui` or `web-ui/apps/admin-ui`, or use root filters:
```bash
pnpm install
pnpm dev     # needs cms-server on :38080 and dev Nginx on :8081 (see root AGENTS.md)
pnpm build   # tsc -b && vite build — the type check
pnpm test    # where package test infrastructure exists
```

## Wiring
- Vite proxies `/api` → `http://localhost:38080` and `/uploads` → `http://localhost:8081` (prefix stripped).
- Auth is the server's Redis cookie session (`SESSION`); requests send credentials.
- Mutations send `X-XSRF-TOKEN` from the `XSRF-TOKEN` cookie; `POST /api/admin/login` is exempt.
- Dev CORS origins live in `application-dev.yml` (`cms.security.cors.allowed-origins`).
- Shared packages: apps must declare `@cms/components` and `@cms/ui` via workspace dependencies.
- Shared theme tokens: both apps import `apps/theme-tokens.css` and `apps/theme.css` through the active `src/styles/index.css` entry (ADR-0014); change shared tokens only there.

## Demo data (`dev` profile)
`DevShowcaseDataSeeder` seeds site `huatian` with articles in every lifecycle state, columns, media, and tags.

| Account | Password | Role |
|---|---|---|
| `superadmin` | `DevSuperAdmin123` | platform super admin |
| `demo-admin` | `DevDemoPassword123` | site ADMIN |
| `demo-editor` | `DevDemoPassword123` | site EDITOR |
| `demo-auditor` | `DevDemoPassword123` | site AUDITOR |
