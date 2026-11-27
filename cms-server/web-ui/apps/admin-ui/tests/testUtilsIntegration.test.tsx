/**
 * admin-ui — 全链路集成测试
 *
 * 覆盖场景：
 * 1. Declarative Router + preloadedState + RTK Query (useGetMeQuery) + MSW
 * 2. Declarative Router + useParams + currentSiteSlice + RTK Query + MSW
 * 3. Data Router loader + RTK Query initiate (store-aware) + MSW
 * 4. Data Router action (React Router <Form>) + RTK Query + MSW (请求体校验 & redirect)
 * 5. Data Router loader error → 路由级 ErrorBoundary (useRouteError)
 * 6. 组件级 @cms/ui ErrorBoundary 的渲染异常捕获
 */
import { http, HttpResponse } from '@cms/test-utils/msw-node';
import {
  Form,
  type ActionFunctionArgs,
  redirect,
  useParams,
  useRouteError,
} from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { articleApi } from '../src/entities/article/api/articleApi';
import { useCurrentSite } from '../src/entities/session';
import { sessionApi } from '../src/entities/session/api/sessionApi';
import { ErrorBoundary } from '../src/shared/ui';
import { server } from './mocks/server';
import {
  renderHookWithProviders,
  renderWithProviders,
  screen,
  waitFor,
} from './test-utils';

// ─── 测试用 Stubs ─────────────────────────────────────────────────────────────

function MeDisplay() {
  const { data, isLoading, isError } = sessionApi.endpoints.getMe.useQuery();
  if (isLoading) return <p>loading...</p>;
  if (isError) return <p>error</p>;
  return <p>user:{data?.username}</p>;
}

function ArticleParamsDisplay() {
  const { id } = useParams<{ id: string }>();
  const { currentSite: siteCode } = useCurrentSite();
  const { data, isLoading } = articleApi.endpoints.getArticle.useQuery({
    siteCode,
    articleId: Number(id),
  });
  if (isLoading) return <p>loading...</p>;
  return <p>{data?.title}</p>;
}

function ErrorThrower({ shouldThrow }: { shouldThrow: boolean }) {
  if (shouldThrow) throw new Error('render error');
  return <p>正常渲染</p>;
}

function RouteErrorDisplay() {
  const error = useRouteError() as { message?: string; status?: number } | undefined;
  return <p>route-error:{error?.message ?? String(error)}</p>;
}

// ─── 测试套件 ──────────────────────────────────────────────────────────────────

describe('admin-ui — Declarative Router + RTK Query + MSW', () => {
  it('通过 MSW 拦截 /api/admin/me 渲染用户名', async () => {
    renderWithProviders(<MeDisplay />, { route: '/dashboard' });
    await waitFor(() => expect(screen.getByText('user:demo-editor')).toBeInTheDocument());
  });

  it('preloadedState 注入 currentSite 并透明暴露给 store', () => {
    const { store } = renderWithProviders(<MeDisplay />, {
      preloadedState: { currentSite: { siteCode: 'other-site' } },
    });
    expect(store.getState().currentSite.siteCode).toBe('other-site');
  });

  it('server.use() 覆写 handler → RTK Query 返回 401 error', async () => {
    server.use(
      http.get('/api/admin/me', () => {
        return HttpResponse.json(
          { status: 401, title: 'Unauthorized', detail: '未登录' },
          { status: 401 }
        );
      })
    );
    renderWithProviders(<MeDisplay />);
    await waitFor(() => expect(screen.getByText('error')).toBeInTheDocument());
  });

  it('renderHookWithProviders 联合 RTK Query hook + MSW', async () => {
    const { result } = renderHookWithProviders(() => sessionApi.endpoints.getMe.useQuery());
    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(result.current.data?.username).toBe('demo-editor');
  });
});

describe('admin-ui — Declarative Router + useParams + currentSiteSlice + RTK Query + MSW', () => {
  it('useParams 解析 articleId 并结合 currentSite 发起 RTK Query 请求', async () => {
    renderWithProviders(<ArticleParamsDisplay />, {
      route: '/articles/101/edit',
      routePath: '/articles/:id/edit',
      preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    await waitFor(() => expect(screen.getByText('huatian 文章 #101')).toBeInTheDocument());
  });
});

describe('admin-ui — Data Router loader + RTK Query initiate + MSW', () => {
  it('loader 通过 store.dispatch(initiate) 预取 getMe，组件命中缓存', async () => {
    renderWithProviders(<MeDisplay />, {
      routerMode: 'data',
      routePath: '/dashboard',
      route: '/dashboard',
      createLoader: store => async () => {
        await store.dispatch(sessionApi.endpoints.getMe.initiate());
        return null;
      },
    });
    await waitFor(() => expect(screen.getByText('user:demo-editor')).toBeInTheDocument());
  });

  it('loader 返回 MSW 500 → 路由级 ErrorBoundary 捕获错误', async () => {
    server.use(
      http.get('/api/admin/me', () => {
        return HttpResponse.json(
          { status: 500, title: 'Internal Server Error', detail: '服务器异常' },
          { status: 500 }
        );
      })
    );

    renderWithProviders(<MeDisplay />, {
      routerMode: 'data',
      routePath: '/dashboard',
      route: '/dashboard',
      createLoader: store => async () => {
        const result = await store.dispatch(sessionApi.endpoints.getMe.initiate());
        if ('error' in result) {
          const err = result.error as { message?: string };
          throw new Error(err.message ?? 'loader error');
        }
        return null;
      },
      ErrorBoundary: RouteErrorDisplay,
    });

    await waitFor(() => expect(screen.getByText(/route-error:/)).toBeInTheDocument());
  });
});

describe('admin-ui — Data Router action + RTK Query + MSW (请求体校验 & redirect)', () => {
  it('action POST login 成功后重定向到 /dashboard', async () => {
    function LoginForm() {
      return (
        <Form method="post">
          <input name="username" defaultValue="demo-editor" />
          <input name="password" defaultValue="DevDemoPassword123" />
          <button type="submit">登录</button>
        </Form>
      );
    }
    function Dashboard() {
      return <p>欢迎回来</p>;
    }

    const { user, router } = renderWithProviders(null, {
      routerMode: 'data',
      routes: store => [
        {
          path: '/login',
          element: <LoginForm />,
          action: async ({ request }: ActionFunctionArgs) => {
            const data = await request.formData();
            await store
              .dispatch(
                sessionApi.endpoints.login.initiate({
                  username: String(data.get('username') ?? ''),
                  password: String(data.get('password') ?? ''),
                })
              )
              .unwrap();
            return redirect('/dashboard');
          },
        },
        { path: '/dashboard', element: <Dashboard /> },
      ],
      initialEntries: ['/login'],
    });

    expect(screen.getByRole('button', { name: '登录' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: '登录' }));

    await waitFor(() => expect(screen.getByText('欢迎回来')).toBeInTheDocument());
    expect(router?.state.location.pathname).toBe('/dashboard');
  });
});

describe('admin-ui — 组件级 ErrorBoundary (@cms/ui)', () => {
  it('子树抛出渲染异常时显示 fallback 内容', async () => {
    renderWithProviders(
      <ErrorBoundary appearance="console">
        <ErrorThrower shouldThrow={true} />
      </ErrorBoundary>,
      { withRouter: false }
    );

    await waitFor(() => expect(screen.getByText(/页面渲染出错/)).toBeInTheDocument());
  });
});
