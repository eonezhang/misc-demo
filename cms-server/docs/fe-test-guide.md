# 前端测试指南 (Frontend Testing Guide)

本指南系统性介绍 `cms-server/web-ui` Monorepo 中 `@cms/test-utils` 测试基础设施的设计理念、内部实现原理、适用场景以及开箱即用的完整实战示例。

---

## 目录
1. [工具包架构与设计理念](#1-工具包架构与设计理念)
2. [工具函数原理与适用场景详解](#2-工具函数原理与适用场景详解)
   - [2.1 renderWithRouter](#21-renderwithrouter)
   - [2.2 createTestRenderer](#22-createtestrenderer)
   - [2.3 installMswServer 与 installRelativeUrlFetchShim](#23-installmswserver-与-installrelativeurlfetchshim)
   - [2.4 createMswWorker 与 startMswWorker](#24-createmswworker-与-startmswworker)
3. [子包完整接入代码示例](#3-子包完整接入代码示例)
   - [3.1 Store 工厂改造 (src/app/store.ts)](#31-store-工厂改造-srcappstorets)
   - [3.2 依赖声明与环境配置](#32-依赖声明与环境配置)
   - [3.3 单元测试绑定入口 (tests/test-utils.tsx)](#33-单元测试绑定入口-teststest-utilstsx)
   - [3.4 MSW Server 与 Setup (tests/setup.ts)](#34-msw-server-与-setup-testssetupts)
4. [真实业务测试全场景完整示例](#4-真实业务测试全场景完整示例)
   - [示例 1：声明式路由 + preloadedState + RTK Query + MSW](#示例-1声明式路由--preloadedstate--rtk-query--msw)
   - [示例 2：动态路由参数 (:id) + 跨切片协同查询](#示例-2动态路由参数-id--跨切片协同查询)
   - [示例 3：Data Router Loader 预取与 RTK Query 缓存命中](#示例-3data-router-loader-预取与-rtk-query-缓存命中)
   - [示例 4：Data Router Action 表单提交 + Mutation + 路由重定向](#示例-4data-router-action-表单提交--mutation--路由重定向)
   - [示例 5：路由级 ErrorBoundary 与 @cms/ui 组件级 ErrorBoundary](#示例-5路由级-errorboundary-与-cmsui-组件级-errorboundary)
   - [示例 6：自定义 Hook 独立测试 (renderHookWithProviders)](#示例-6自定义-hook-独立测试-renderhookwithproviders)
   - [示例 7：单用例接口状态覆盖 (server.use 模拟 500/401)](#示例-7单用例接口状态覆盖-serveruse-模拟-500401)
5. [浏览器端 MSW 开发联调 (Browser Worker)](#5-浏览器端-msw-开发联调-browser-worker)
6. [常见排查与最佳实践](#6-常见排查与最佳实践)

---

## 1. 工具包架构与设计理念

在 React 19 + Redux Toolkit 2 + React Router 7 + Vitest 5 的 Monorepo 体系中，传统的测试方案通常会面临以下核心痛点：
1. **单例 Store 导致的状态交叉污染**：若直接复用应用的单例 `store`，前一个用例写入的 Redux slice 状态以及 RTK Query 的 API 缓存会残留在内存中，破坏后续用例的确定性。
2. **Node 24 与 jsdom 环境下的相对 URL 崩溃**：RTK Query 的 `fetchBaseQuery` 通常使用形如 `/api/admin` 的相对 `baseUrl`。Node 24 原生规范严格禁止 `new Request('/api/admin/...')` 相对 URL，会在 MSW 拦截之前就抛出 `TypeError: Failed to parse URL`。
3. **路由形态割裂**：早期组件常用声明式 `<MemoryRouter>`，而新特性或复杂页面采用 Data Router（带 `loader` / `action` / 路由级 `errorElement`），过去测试工具很难用同一套 API 平滑过渡。

```mermaid
flowchart TB
  subgraph TestPackage["@cms/test-utils (packages/test-utils)"]
    RouterUtil["renderWithRouter<br/>(Declarative & Data Router 双模)"]
    RendererFactory["createTestRenderer<br/>(Store生命周期隔离 + RTK Query清理)"]
    MSWNode["@cms/test-utils/msw-node<br/>(Node 24 URL Shim + Vitest 生命周期)"]
    MSWBrowser["@cms/test-utils/msw-browser<br/>(setupWorker + bypass未捕获请求)"]
  end

  subgraph AppLayer["业务子包 (admin-ui / portal-ui)"]
    AppStore["src/app/store.ts<br/>(setupStore 工厂)"]
    AppMocks["src/shared/mocks/<br/>(同构 Handlers & Fixtures)"]
    AppUtils["tests/test-utils.tsx<br/>(renderWithProviders)"]
  end

  RendererFactory --> AppUtils
  AppStore --> AppUtils
  MSWNode --> AppUtils
  AppMocks --> AppUtils
  RouterUtil --> AppUtils
```

---

## 2. 工具函数原理与适用场景详解

### 2.1 renderWithRouter
- **源码文件**：`packages/test-utils/src/renderWithRouter.tsx`
- **实现原理**：
  1. **路由模式自适应**：通过检查参数中是否包含 `routerMode: 'data'`、`loader`、`action`、`routes`、`ErrorBoundary` 或 `errorElement`。若命中，则自动切换至 Data Router 模式；否则默认使用轻量级 Declarative 模式。
  2. **Data Router 分支**：内部调用 `createMemoryRouter(routes, { initialEntries, initialIndex, hydrationData })` 创建内存数据路由器，并将被测 UI 挂载为路由的 element，最终通过 `<RouterProvider router={router} />` 渲染；返回结果中额外包含 `router` 实例以供断言 URL、路由状态或 loader/action 结果。
  3. **Declarative 分支**：当提供 `routePath` 时（如 `/articles/:id`），自动在 UI 外层包裹 `<Routes><Route path={routePath} element={ui} />{extraRoutes}</Routes>`，确保组件内 `useParams()`、`useLocation()` 能正确匹配；外层由 `<MemoryRouter initialEntries={...}>` 提供路由上下文。
  4. **事件驱动**：自动调用 `userEvent.setup()` 并在返回对象中附带 `user`，避免在每个测试用例中重复手动实例化。
- **适用场景**：纯 UI 组件、通用展示控件、无需访问 Redux / RTK Query 的纯路由导航组件测试。

### 2.2 createTestRenderer
- **源码文件**：`packages/test-utils/src/createTestRenderer.tsx`
- **实现原理**：
  1. **高阶工厂抽象**：接收子包提供的 `makeStore` 工厂函数、可选的全局 `defaultWrapper`（如全局样式或主题 Provider）以及 `onStoreCleanup` 回调。
  2. **测试状态完全隔离**：每次调用 `renderWithProviders(ui, options)` 或 `renderHookWithProviders(hook, options)` 时，若未显式传入现有 `store`，会通过 `makeStore(preloadedState)` 创建一个**全新的 Store 实例**，记录在内部集合中。
  3. **Store 注入 Data Router**：在 Data Router 模式下，允许通过 `routes: (store) => RouteObject[]` 或 `createLoader: (store) => LoaderFunction` 将当前用例专属的 `store` 注入路由，使得 `loader` 和 `action` 能够直接调用 `store.dispatch(api.endpoints.x.initiate(...))` 进行预取或写入。
  4. **自动回收与防泄漏**：利用 Vitest 的 `afterEach` 钩子，优先执行 React Testing Library 的 `cleanup()` 卸载 DOM，随后遍历当前用例生成的 stores 调用 `onStoreCleanup(store)`（如 `store.dispatch(baseApi.util.resetApiState())`），彻底清除定时器与缓存。
- **适用场景**：具备独立 Redux Toolkit 全局状态及 RTK Query 服务状态的子包统一测试入口封装。

### 2.3 installMswServer 与 installRelativeUrlFetchShim
- **源码文件**：`packages/test-utils/src/msw-node.ts`
- **实现原理**：
  1. **相对 URL 拦截 Shim (`installRelativeUrlFetchShim`)**：在全局 `globalThis` 上替换原生 `Request` 与 `fetch`，使用 `Symbol.for` 保障幂等性。当探测到请求路径以 `/` 开头时，以 `window.location.origin`（jsdom 默认为 `http://localhost:3000` 或回退至 `http://localhost`）补全完整 URL。这彻底解决了 Node 24 严格校验 URL 导致 RTK Query `fetchBaseQuery` 无法构造相对路径请求的缺陷。
  2. **生命周期全托管 (`installMswServer`)**：封装 Vitest 的 `beforeAll(() => server.listen())`、`afterEach(() => server.resetHandlers())` 与 `afterAll(() => server.close())`。确保单测在启动时开启拦截、每个用例结束后自动重置所有 `server.use()` 覆写的临时 handler，避免测试间 mock 逻辑泄露。
- **适用场景**：子包的 `tests/setup.ts` 测试启动引导文件，单测阶段网络模拟基建。

### 2.4 createMswWorker 与 startMswWorker
- **源码文件**：`packages/test-utils/src/msw-browser.ts`
- **实现原理**：
  基于 MSW 的 `setupWorker`，预设 `onUnhandledRequest: 'bypass'` 配置，确保开发态未被 mock 的静态资源或外部第三方请求能够穿透放行。
- **适用场景**：本地开发环境（如 `pnpm dev`）无后端服务时的全流程脱机联调。

---

## 3. 子包完整接入代码示例

以下展示一个子包从零接入完整测试体系所需的全部文件与代码：

### 3.1 Store 工厂改造 (`src/app/store.ts`)
```ts
// apps/admin-ui/src/app/store.ts
import { combineSlices, configureStore } from '@reduxjs/toolkit';
import { currentSiteListener, currentSiteSlice } from '../entities/session';
import { baseApi } from '../shared/api';

// 1. 合并所有 API 与业务 Slice
export const rootReducer = combineSlices(baseApi, currentSiteSlice);
export type RootState = ReturnType<typeof rootReducer>;

// 2. 导出创建全新 Store 实例的工厂函数（接收可选 preloadedState）
export function setupStore(preloadedState?: Partial<RootState>) {
  return configureStore({
    reducer: rootReducer,
    preloadedState,
    middleware: getDefaultMiddleware =>
      getDefaultMiddleware()
        .prepend(currentSiteListener.middleware)
        .concat(baseApi.middleware),
  });
}

export type AppStore = ReturnType<typeof setupStore>;
export type AppDispatch = AppStore['dispatch'];

// 3. 生产运行时依然导出默认单例 store，向后兼容零破坏
export const store = setupStore();
```

### 3.2 依赖声明与环境配置
在应用目录的 `package.json` 中引入工具包与 MSW：
```json
{
  "devDependencies": {
    "@cms/test-utils": "workspace:*",
    "msw": "catalog:",
    "vitest": "catalog:",
    "@testing-library/jest-dom": "catalog:",
    "@testing-library/react": "catalog:"
  }
}
```

在 `tsconfig.node.json`（或测试使用的 tsconfig）中引入类型声明：
```json
{
  "extends": "../../tsconfig.react.json",
  "compilerOptions": {
    "tsBuildInfoFile": "./node_modules/.tmp/tsconfig.node.tsbuildinfo",
    "types": ["node", "vitest/globals", "@testing-library/jest-dom"]
  },
  "include": ["vite.config.ts", "vitest.config.ts", "tests", "src/**/*.test.ts"]
}
```

### 3.3 单元测试绑定入口 (`tests/test-utils.tsx`)
```tsx
// apps/admin-ui/tests/test-utils.tsx
import '@testing-library/jest-dom/vitest';
import { createTestRenderer } from '@cms/test-utils';
import { setupStore, type AppStore, type RootState } from '../src/app/store';
import { baseApi } from '../src/shared/api';

// 实例化测试渲染器，注入清理逻辑
const renderer = createTestRenderer<RootState, AppStore>({
  makeStore: setupStore,
  onStoreCleanup: store => {
    // 每次测试用例结束后重置 RTK Query 缓存与订阅
    store.dispatch(baseApi.util.resetApiState());
  },
});

export const { renderWithProviders, renderHookWithProviders } = renderer;
export * from '@cms/test-utils';
export { server } from './mocks/server';
export { setupStore, type AppDispatch, type AppStore, type RootState } from '../src/app/store';
```

### 3.4 MSW Server 与 Setup (`tests/setup.ts`)
```ts
// apps/admin-ui/tests/mocks/server.ts
import { createMswServer } from '@cms/test-utils/msw-node';
import { adminHandlers } from '../../src/shared/mocks';

export const server = createMswServer(...adminHandlers);
```

```ts
// apps/admin-ui/tests/setup.ts
import { installMswServer } from '@cms/test-utils/msw-node';
import { server } from './mocks/server';

// 自动完成监听、重置与 URL Shim 注入
installMswServer(server);
```

并在 `vitest.config.ts` 中配置 setup 文件：
```ts
// apps/admin-ui/vitest.config.ts
import { defineConfig, mergeConfig } from 'vitest/config';
import viteConfig from './vite.config';
import { sharedVitestConfig } from '../../vitest.shared';

export default mergeConfig(
  viteConfig,
  mergeConfig(
    sharedVitestConfig,
    defineConfig({
      test: {
        name: 'admin-ui',
        include: ['tests/**/*.{test,spec}.{ts,tsx}'],
        setupFiles: ['../../vitest.setup.ts', './tests/setup.ts'],
      },
    })
  )
);
```

---

## 4. 真实业务测试全场景完整示例

以下示例均取自真实系统业务场景，包含完整组件代码、类型、Handler 及断言。

### 示例 1：声明式路由 + preloadedState + RTK Query + MSW
**场景**：页面组件挂载时通过 RTK Query 发起数据拉取，同时测试组件从 Redux slice 中消费初始状态。

```tsx
import { describe, expect, it } from 'vitest';
import { renderWithProviders, screen, waitFor } from './test-utils';
import { sessionApi } from '../src/entities/session/api/sessionApi';

// 待测组件
function CurrentUserProfile() {
  const { data, isLoading, isError } = sessionApi.endpoints.getMe.useQuery();

  if (isLoading) return <div>正在获取账户信息...</div>;
  if (isError) return <div>获取账户失败</div>;
  return (
    <div>
      <span>用户: {data?.username}</span>
      <span>角色: {data?.sites[0]?.role}</span>
    </div>
  );
}

describe('CurrentUserProfile', () => {
  it('正确响应 MSW 模拟数据并渲染用户信息', async () => {
    // 渲染时注入预设 Redux 状态与路由
    renderWithProviders(<CurrentUserProfile />, {
      route: '/dashboard',
      preloadedState: {
        currentSite: { siteCode: 'huatian' },
      },
    });

    // 初始 loading 断言
    expect(screen.getByText('正在获取账户信息...')).toBeInTheDocument();

    // 异步等待 RTK Query 成功接收 MSW 响应并渲染
    await waitFor(() => {
      expect(screen.getByText('用户: demo-editor')).toBeInTheDocument();
      expect(screen.getByText('角色: EDITOR')).toBeInTheDocument();
    });
  });

  it('preloadedState 能够正确初始化 store', () => {
    const { store } = renderWithProviders(<CurrentUserProfile />, {
      preloadedState: {
        currentSite: { siteCode: 'custom-site' },
      },
    });

    expect(store.getState().currentSite.siteCode).toBe('custom-site');
  });
});
```

---

### 示例 2：动态路由参数 (:id) + 跨切片协同查询
**场景**：组件从 URL path 提取 `:id`，并结合当前选中的站点 `siteCode` 调用 RTK Query 查询文章详情。

```tsx
import { describe, expect, it } from 'vitest';
import { useParams } from 'react-router-dom';
import { renderWithProviders, screen, waitFor } from './test-utils';
import { articleApi } from '../src/entities/article/api/articleApi';
import { useCurrentSite } from '../src/entities/session';

// 待测组件
function ArticleDetailHeader() {
  const { id } = useParams<{ id: string }>();
  const { currentSite: siteCode } = useCurrentSite();
  const { data, isLoading } = articleApi.endpoints.getArticle.useQuery({
    siteCode,
    articleId: Number(id),
  });

  if (isLoading) return <div>加载文章中...</div>;
  return (
    <header>
      <h1>{data?.title}</h1>
      <p>作者: {data?.authorUsername}</p>
    </header>
  );
}

describe('ArticleDetailHeader', () => {
  it('通过 routePath 提取动态参数并结合 siteCode 发起请求', async () => {
    renderWithProviders(<ArticleDetailHeader />, {
      route: '/articles/101/edit',
      routePath: '/articles/:id/edit',
      preloadedState: {
        currentSite: { siteCode: 'huatian' },
      },
    });

    await waitFor(() => {
      expect(screen.getByText('huatian 文章 #101')).toBeInTheDocument();
      expect(screen.getByText('作者: demo-editor')).toBeInTheDocument();
    });
  });
});
```

---

### 示例 3：Data Router Loader 预取与 RTK Query 缓存命中
**场景**：在 React Router 7 的 Data Mode 下，路由进入前通过 `loader` 派发 RTK Query 的 `initiate()` 进行预热，组件渲染时直接秒开无 loading。

```tsx
import { describe, expect, it } from 'vitest';
import { renderWithProviders, screen, waitFor } from './test-utils';
import { sessionApi } from '../src/entities/session/api/sessionApi';

function Dashboard() {
  // 组件正常调用 Hook
  const { data, isLoading } = sessionApi.endpoints.getMe.useQuery();
  if (isLoading) return <div>正在加载...</div>;
  return <div>欢迎回到控制台: {data?.username}</div>;
}

describe('Data Router Loader 预取', () => {
  it('loader 提前完成 dispatch initiate，组件无需展示 Loading', async () => {
    renderWithProviders(<Dashboard />, {
      routerMode: 'data',
      route: '/dashboard',
      routePath: '/dashboard',
      // createLoader 接收当次测试的独立 store 实例
      createLoader: store => async () => {
        await store.dispatch(sessionApi.endpoints.getMe.initiate());
        return null;
      },
    });

    // 由于 loader 已提前解析并写入缓存，组件初始渲染即直接展示数据
    await waitFor(() => {
      expect(screen.getByText('欢迎回到控制台: demo-editor')).toBeInTheDocument();
    });
    expect(screen.queryByText('正在加载...')).not.toBeInTheDocument();
  });
});
```

---

### 示例 4：Data Router Action 表单提交 + Mutation + 路由重定向
**场景**：页面包含登录表单，提交后触发路由 `action` 执行 RTK Query Mutation，接口返回 204 后重定向至目标页面。

```tsx
import { describe, expect, it } from 'vitest';
import { Form, redirect, type ActionFunctionArgs } from 'react-router-dom';
import { renderWithProviders, screen, waitFor } from './test-utils';
import { sessionApi } from '../src/entities/session/api/sessionApi';

function LoginForm() {
  return (
    <Form method="post">
      <label htmlFor="username">账号</label>
      <input id="username" name="username" defaultValue="demo-editor" />
      <label htmlFor="password">密码</label>
      <input id="password" name="password" type="password" defaultValue="DevDemoPassword123" />
      <button type="submit">立即登录</button>
    </Form>
  );
}

function AdminHome() {
  return <h1>管理后台主页</h1>;
}

describe('Data Router Action 流程', () => {
  it('表单提交执行 mutation 并在成功后重定向', async () => {
    const { user, router } = renderWithProviders(null, {
      routerMode: 'data',
      initialEntries: ['/login'],
      // routes 支持工厂函数，直接接收测试 store
      routes: store => [
        {
          path: '/login',
          element: <LoginForm />,
          action: async ({ request }: ActionFunctionArgs) => {
            const formData = await request.formData();
            await store
              .dispatch(
                sessionApi.endpoints.login.initiate({
                  username: String(formData.get('username') ?? ''),
                  password: String(formData.get('password') ?? ''),
                })
              )
              .unwrap();
            return redirect('/home');
          },
        },
        {
          path: '/home',
          element: <AdminHome />,
        },
      ],
    });

    expect(screen.getByRole('button', { name: '立即登录' })).toBeInTheDocument();

    // 触发点击提交
    await user.click(screen.getByRole('button', { name: '立即登录' }));

    // 断言完成重定向，目标页内容出现
    await waitFor(() => {
      expect(screen.getByText('管理后台主页')).toBeInTheDocument();
    });
    expect(router?.state.location.pathname).toBe('/home');
  });
});
```

---

### 示例 5：路由级 ErrorBoundary 与 @cms/ui 组件级 ErrorBoundary

#### 1. 路由级 ErrorBoundary（捕获 Loader/Action 失败）：
```tsx
import { describe, expect, it } from 'vitest';
import { useRouteError } from 'react-router-dom';
import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { renderWithProviders, screen, waitFor, server } from './test-utils';
import { sessionApi } from '../src/entities/session/api/sessionApi';

function RouteErrorPage() {
  const error = useRouteError() as { message?: string };
  return <div>页面加载失败：{error?.message}</div>;
}

it('loader 中请求失败抛出异常，触发路由级 ErrorBoundary', async () => {
  // 覆写接口返回 500
  server.use(
    http.get('/api/admin/me', () => {
      return HttpResponse.json(
        { status: 500, detail: '权限服务宕机' },
        { status: 500 }
      );
    })
  );

  renderWithProviders(<div>正常工作台</div>, {
    routerMode: 'data',
    route: '/dashboard',
    routePath: '/dashboard',
    createLoader: store => async () => {
      const result = await store.dispatch(sessionApi.endpoints.getMe.initiate());
      if ('error' in result) {
        throw new Error('鉴权服务不可用');
      }
      return null;
    },
    ErrorBoundary: RouteErrorPage,
  });

  await waitFor(() => {
    expect(screen.getByText('页面加载失败：鉴权服务不可用')).toBeInTheDocument();
  });
});
```

#### 2. 组件级 `@cms/ui` ErrorBoundary（捕获 React 树渲染时崩溃）：
```tsx
import { describe, expect, it } from 'vitest';
import { renderWithProviders, screen, waitFor } from './test-utils';
import { ErrorBoundary } from '@cms/ui';

function FaultyWidget({ shouldCrash }: { shouldCrash: boolean }) {
  if (shouldCrash) {
    throw new Error('渲染图表发生致命错误');
  }
  return <div>图表正常展示</div>;
}

it('子组件发生不可逆渲染崩溃时，降级显示 ErrorBoundary', async () => {
  renderWithProviders(
    <ErrorBoundary appearance="console">
      <FaultyWidget shouldCrash={true} />
    </ErrorBoundary>,
    { withRouter: false } // 纯组件测试可关闭 Router 包裹
  );

  await waitFor(() => {
    expect(screen.getByText(/页面渲染出错：渲染图表发生致命错误/)).toBeInTheDocument();
  });
});
```

---

### 示例 6：自定义 Hook 独立测试 (renderHookWithProviders)
**场景**：无需包裹虚拟组件，直接测试联动了 Redux Store 与 MSW 接口的自定义 Hook。

```tsx
import { describe, expect, it } from 'vitest';
import { renderHookWithProviders, waitFor } from './test-utils';
import { sessionApi } from '../src/entities/session/api/sessionApi';

describe('useGetMeQuery Hook', () => {
  it('正确拉取数据并更新 Hook 状态', async () => {
    const { result } = renderHookWithProviders(
      () => sessionApi.endpoints.getMe.useQuery(),
      {
        preloadedState: {
          currentSite: { siteCode: 'huatian' },
        },
      }
    );

    // 初始状态
    expect(result.current.isLoading).toBe(true);

    // 等待 MSW 拦截并返回数据
    await waitFor(() => {
      expect(result.current.isSuccess).toBe(true);
    });

    expect(result.current.data?.username).toBe('demo-editor');
    expect(result.current.data?.staffAccountId).toBe(7);
  });
});
```

---

### 示例 7：单用例接口状态覆盖 (server.use 模拟 500/401)
**场景**：默认 handler 返回 200，但针对特定用例需要覆盖为 401 或 500 验证边界错误逻辑。

```tsx
import { describe, expect, it } from 'vitest';
import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { renderWithProviders, screen, waitFor, server } from './test-utils';
import { sessionApi } from '../src/entities/session/api/sessionApi';

function AuthGuard() {
  const { isError, error } = sessionApi.endpoints.getMe.useQuery();
  if (isError) {
    return <div>未授权，错误状态码: {(error as { status: number })?.status}</div>;
  }
  return <div>登录有效</div>;
}

describe('AuthGuard 异常场景', () => {
  it('模拟 401 Unauthorized 响应', async () => {
    // 覆盖默认 handler（仅对本测试用例生效，afterEach 自动恢复）
    server.use(
      http.get('/api/admin/me', () => {
        return HttpResponse.json(
          { status: 401, title: 'Unauthorized', detail: '会话已过期' },
          { status: 401 }
        );
      })
    );

    renderWithProviders(<AuthGuard />);

    await waitFor(() => {
      expect(screen.getByText('未授权，错误状态码: 401')).toBeInTheDocument();
    });
  });

  it('随后的测试用例自动恢复为默认 handler', async () => {
    renderWithProviders(<AuthGuard />);

    // 自动重置生效，无需手动 cleanup
    await waitFor(() => {
      expect(screen.getByText('登录有效')).toBeInTheDocument();
    });
  });
});
```

---

## 5. 浏览器端 MSW 开发联调 (Browser Worker)

除了在 Vitest 单测中运行，同一套 handlers 还可以在本地前端开发阶段由浏览器 Service Worker 拦截，实现前后端脱机开发。

### 1. 导出 Worker 启动函数 (`src/shared/mocks/browser.ts`)
```ts
// apps/admin-ui/src/shared/mocks/browser.ts
import { createMswWorker, startMswWorker } from '@cms/test-utils/msw-browser';
import { adminHandlers } from './handlers';

export const worker = createMswWorker(...adminHandlers);

export function startAdminMockWorker() {
  return startMswWorker(worker);
}
```

### 2. 应用入口条件式加载 (`src/main.tsx`)
```tsx
// apps/admin-ui/src/main.tsx
import React from 'react';
import ReactDOM from 'react-dom/client';
import { Provider } from 'react-redux';
import { App } from './app/App';
import { store } from './app/store';

async function bootstrap() {
  // 仅在 DEV 且显式传入环境变量时加载，生产打包体积零影响
  if (import.meta.env.DEV && import.meta.env.VITE_ENABLE_MSW === 'true') {
    const { startAdminMockWorker } = await import('./shared/mocks/browser');
    await startAdminMockWorker();
  }

  ReactDOM.createRoot(document.getElementById('root')!).render(
    <React.StrictMode>
      <Provider store={store}>
        <App />
      </Provider>
    </React.StrictMode>
  );
}

void bootstrap();
```

### 3. 本地启动命令
```bash
# 启动 admin-ui 并启用浏览器 Mock
VITE_ENABLE_MSW=true pnpm --filter @cms/admin-ui dev

# 启动 portal-ui 并启用浏览器 Mock
VITE_ENABLE_MSW=true pnpm --filter @cms/portal-ui dev
```
打开浏览器控制台，可观察到 `[MSW] Mocking enabled.` 提示，页面发出的 `/api/admin/*` 请求均被 Service Worker 本地接管。

---

## 6. 常见排查与最佳实践

| 现象 / 报错 | 原因分析 | 解决方案 |
|---|---|---|
| `Property 'toBeInTheDocument' does not exist` | 测试文件所在工程的 TS 缺少 jest-dom 扩展匹配器类型 | 在 `tests/test-utils.tsx` 顶部添加 `import '@testing-library/jest-dom/vitest';` |
| `TypeError: Failed to parse URL from /api/...` | Node 24 原生规范禁止直接创建相对路径 Request | 确保在 `tests/setup.ts` 中调用了 `installMswServer(server)`，它内置了针对 jsdom 的 URL Shim |
| 前后测试互相干扰 / 状态未重置 | 跨用例复用了同一个单例 store | 使用 `renderWithProviders` 内部自动生成的独立 `store`，禁止在测试中 import 生产的 `store` 单例 |
| 异步断言时而失败 (Flaky Test) | DOM 更新是异步微任务，使用了同步的 `getBy*` 断言 | 断言必须放在 `await waitFor(() => expect(...).toBeInTheDocument())` 内，或使用 `await screen.findBy*` |
| 控制台警告 `No HydrateFallback element provided` | Data Router 初始水合提示 | 属于 React Router Data Mode 正常日志；如需静默，可在选项中传入 `hydrateFallbackElement: <div />` |
