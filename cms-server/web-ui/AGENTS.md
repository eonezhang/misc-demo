# AGENTS.md — mock-ui

Two independent Vite SPAs (React 19, TypeScript, Tailwind CSS v4, lucide-react), each with its own `pnpm` lockfile:
- `frontend-ui` (:5173): reader portal — homepage layout modules, article list/detail, subscription paywall, site switcher.
- `admin-ui` (:5174): staff and platform console — drafts, review, media, columns, tags, homepage layout, site config, members, staff, RBAC, audit.

## Code rules
Read `../docs/coding-rule/react.md` before writing frontend code. How both apps apply it:
- **Design System & UI Rules**: When the task involves design, UI components, layout, styling, design tokens, themes, or accessibility, MUST read and strictly adhere to `admin-ui/DESIGN.md (or frontend-ui/DESIGN.md)` as the authoritative design contract.
- **FSD layers** under `src/`: `app` → `pages` → `widgets` → `features` → `entities` → `shared`; import only downward, never across slices of the same layer, and only through a slice's `index.ts`. Relative imports (no path alias).
- **Server state = RTK Query.** One `baseApi` per app in `shared/api` (admin: `/api/admin`, CSRF + credentials, errors normalized to `ApiError`); endpoints are injected per slice (`entities/<x>/api`, or `pages/<x>/api` when only one page uses them). Writes invalidate cache tags instead of refetching by hand.
- **Client state = slices** (current site, persisted via listener middleware). Purely visual state stays local to the component.
- **Container / Presenter**: `XxxPage.tsx` wires hooks and handlers; `XxxView.tsx` renders from props and never calls data hooks.
- Site-scoped queries read `currentData`, so switching sites never shows the previous site's data.
- Route-level `ErrorBoundary` (reset on path change) + `Suspense` around lazily loaded pages.

## Commands
Run inside `mock-ui/frontend-ui` or `mock-ui/admin-ui`:
```bash
pnpm install
pnpm dev     # needs cms-server on :38080 and dev Nginx on :8081 (see root AGENTS.md)
pnpm build   # tsc -b && vite build — the type check
```

## Wiring
- Vite proxies `/api` → `http://localhost:38080` and `/uploads` → `http://localhost:8081` (prefix stripped).
- Auth is the server's Redis cookie session (`SESSION`); requests send credentials.
- Mutations send `X-XSRF-TOKEN` from the `XSRF-TOKEN` cookie; `POST /api/admin/login` is exempt.
- Dev CORS origins live in `application-dev.yml` (`cms.security.cors.allowed-origins`).
- Shared theme tokens: `mock-ui/theme.css`, imported by each app's `src/app/styles/index.css` (ADR-0014). Change tokens there, not per app.

## Demo data (`dev` profile)
`DevShowcaseDataSeeder` seeds site `huatian` with articles in every lifecycle state, columns, media, and tags.

| Account | Password | Role |
|---|---|---|
| `superadmin` | `DevSuperAdmin123` | platform super admin |
| `demo-admin` | `DevDemoPassword123` | site ADMIN |
| `demo-editor` | `DevDemoPassword123` | site EDITOR |
| `demo-auditor` | `DevDemoPassword123` | site AUDITOR |
