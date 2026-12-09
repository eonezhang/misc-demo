---
trigger: always_on
---
# web-ui module folder structure

Applies to `cms-server/web-ui/`, a pnpm + Nx workspace holding React 19 apps and shared
packages. Not `micro-kernel-fe` — that is a separate, unrelated frontend.

## The workspace

```text
web-ui/
├── apps/
│   ├── admin-ui/       # staff console, Vite SPA on :5174
│   ├── portal-ui/      # visitor portal, Vite SPA
│   └── portal-web/     # Next.js App Router; FSD-exempt, see below
├── packages/
│   ├── components/     # shared primitives; the only implementation of them
│   ├── ui/             # shared ErrorBoundary, LoadingState
│   ├── utils/          # shared helpers
│   └── test-utils/     # shared render helpers
├── apps/theme-tokens.css   # design-token SSOT for both apps
└── apps/theme.css          # light/dark mapping SSOT
```

`apps/` and `packages/` are the only two workspace roots. A new app or package goes in
one of them; nothing else is added at the top level.

## FSD layers

`admin-ui/src` and `portal-ui/src` are Feature-Sliced Design. Six layers, top to bottom:

```text
src/
├── app/          # providers, layouts, global styles, router
├── pages/        # one slice per route
├── widgets/      # composed blocks (header, sidebar, footer)
├── features/     # user actions (auth, pick-media, switch-site)
├── entities/     # business nouns (article, topic, media, session)
└── shared/       # api, lib, ui, mocks — no business knowledge
```

Imports flow **downward only**: `app → pages → widgets → features → entities → shared`.
A `features` slice may import from `entities`, never the reverse.

Two things are forbidden regardless of direction:

- Importing across slices of the same layer (`features/auth` → `features/pick-media`).
- Reaching into a slice's internals instead of its `index.ts`.

Every slice exports through its own `index.ts`. That file is the slice's entire public
surface; `entities/article/index.ts` decides what the rest of the app may see.

An empty slice folder is not a slice — `pages/platform-roles/` has no files and no entry,
so nothing imports it. Delete it rather than giving it an `index.ts`.

## Inside a slice

Accepted folders, all optional — use only what the slice needs:

| Folder | Holds |
| --- | --- |
| `api/` | RTK Query endpoints injected into `baseApi` |
| `model/` | types, selectors, hooks, business state logic |
| `ui/` | presentational components |
| `lib/` | pure helpers private to this slice |

`index.ts` sits at the slice root and re-exports the public parts.

## Container / Presenter

A page slice splits behavior from rendering:

- `XxxPage.tsx` — wires hooks, reads params, owns handlers.
- `XxxView.tsx` — takes props and renders. Never calls a data hook.

`pages/articles/ui/ArticlesPage.tsx` + `ArticlesView.tsx` is the reference pair.

## State

**Server state is RTK Query.** One `baseApi` per app in `shared/api` (admin: `/api/admin`,
CSRF + credentials, errors normalized to `ApiError`). Endpoints are injected per slice —
`entities/<x>/api/`, or `pages/<x>/api/` when only one page uses them. A write invalidates
cache tags; it never refetches by hand.

**Client state is slices** — current site, persisted through listener middleware. State
that only affects one component's rendering stays local to that component.

## Shared packages

Apps consume `@cms/components` and `@cms/ui` through their public entry. Do not rebuild a
primitive, `ErrorBoundary`, or `LoadingState` inside an app — that is the duplication the
packages exist to prevent.

## Theme

`apps/theme-tokens.css` is the single source of design tokens; `apps/theme.css` maps
light/dark. Both apps import them through `src/styles/index.css`. An app's `index.css` may
override density variables and add business typography, nothing else. A second
`tokens.css` or `theme.css` inside an app defeats the single source.

## portal-web is different

`apps/portal-web` is Next.js App Router (`app/[siteCode]/…`) and does **not** use FSD
layers. Its layout is `app/`, `components/`, `lib/`, `styles/`, `tests/`, following Next
conventions. It still consumes `@cms/components`. Do not force FSD structure onto it.

## Paths

Vite resolves `@` to `src` (`apps/<app>/vite.config.ts`), and ~40 files in `admin-ui`
already import through `@/shared/api` and similar. `@/` is legal and preferred for
reaching a slice entry from another layer. Inside one slice, relative paths stay
relative.

## Testing

Per-app `tests/` at the app root holds integration tests named after the behavior
(`articleDraftWorkspace.test.ts`). Unit tests may sit beside the source. Shared setup is
`vitest.setup.ts` + `vitest.shared.ts` at the workspace root.

## Naming

- Slices are lowercase-kebab: `article-editor`, `pick-media`, `switch-site`.
- Components `PascalCase.tsx`; hooks `useXxx.ts`; endpoint modules `xxxApi.ts`.
- Page slices carry `XxxPage.tsx` + `XxxView.tsx`; both, or neither.

This restates `web-ui/AGENTS.md` and `docs/coding-rule/react.md`. Where they disagree with
the code, the code wins — `AGENTS.md` still says "no path alias" while 40 files use `@/`.
Backend layout is in `backend-module-structure.md`.