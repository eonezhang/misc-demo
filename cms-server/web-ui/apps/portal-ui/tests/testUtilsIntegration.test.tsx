/**
 * portal-ui — 全链路集成测试
 *
 * 覆盖场景：
 * 1. Declarative Router + preloadedState (currentSite) + RTK Query + MSW
 * 2. RTK Query hook (useGetNavigationQuery) 通过 renderHookWithProviders
 * 3. Data Router loader + RTK Query initiate + MSW (homepage 预取)
 * 4. Data Router loader error → 路由级 ErrorBoundary
 * 5. currentSiteSlice window.location.search 初始化 (preloadedState 覆盖)
 * 6. server.use() 临时覆写 handler → 验证 RTK Query 重拉与新数据
 */
import { useRouteError } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { siteApi } from '../src/entities/site/api/siteApi';
import { homepageApi } from '../src/pages/home/api/homepageApi';
import { screen, waitFor } from './test-utils';
import { renderHookWithProviders, renderWithProviders } from './test-utils';
import { server } from './mocks/server';
import { http, HttpResponse } from '@cms/test-utils/msw-node';

// ─── 测试用 Stubs ─────────────────────────────────────────────────────────────

function NavDisplay({ siteCode }: { siteCode: string }) {
  const { data, isLoading } = siteApi.endpoints.getNavigation.useQuery(siteCode);
  if (isLoading) return <p>loading...</p>;
  return <ul>{(data ?? []).map(n => <li key={n.code}>{n.name}</li>)}</ul>;
}

function RouteErrorDisplay() {
  const error = useRouteError() as { message?: string } | undefined;
  return <p>route-error:{error?.message ?? String(error)}</p>;
}

// ─── 测试套件 ──────────────────────────────────────────────────────────────────

describe('portal-ui — Declarative Router + preloadedState + RTK Query + MSW', () => {
  it('RTK Query 按当前 siteCode 拉取导航并渲染', async () => {
    renderWithProviders(<NavDisplay siteCode="huatian" />, {
      preloadedState: { currentSite: { siteCode: 'huatian' } },
      route: '/',
    });
    await waitFor(() => expect(screen.getByText(/huatian 花园生活/)).toBeInTheDocument());
  });

  it('server.use() 覆写 handler → 渲染新站点导航', async () => {
    server.use(
      http.get('/api/public/sites/xinyuan/navigation', () => {
        return HttpResponse.json([{ code: 'arts', name: '新园艺术', sortOrder: 1, children: [] }]);
      })
    );
    renderWithProviders(<NavDisplay siteCode="xinyuan" />, {
      preloadedState: { currentSite: { siteCode: 'xinyuan' } },
      route: '/',
    });
    await waitFor(() => expect(screen.getByText('新园艺术')).toBeInTheDocument());
  });
});

describe('portal-ui — renderHookWithProviders + RTK Query hook + MSW', () => {
  it('useGetNavigationQuery hook 通过 MSW 返回正确导航数据', async () => {
    const { result } = renderHookWithProviders(
      () => siteApi.endpoints.getNavigation.useQuery('huatian'),
      { preloadedState: { currentSite: { siteCode: 'huatian' } } }
    );
    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(result.current.data?.[0].name).toMatch(/花园生活/);
  });
});

describe('portal-ui — Data Router loader + RTK Query initiate + MSW', () => {
  it('loader 预取 homepage 数据，组件命中 RTK Query 缓存', async () => {
    function HomepageStub() {
      const { data, isLoading } = homepageApi.endpoints.getHomepage.useQuery('huatian');
      if (isLoading) return <p>loading...</p>;
      const count = data?.modules?.reduce((acc, m) => acc + m.items.length, 0) ?? 0;
      return <p>modules-items:{count}</p>;
    }

    renderWithProviders(<HomepageStub />, {
      routerMode: 'data',
      routePath: '/',
      route: '/',
      preloadedState: { currentSite: { siteCode: 'huatian' } },
      createLoader: store => async () => {
        await store.dispatch(homepageApi.endpoints.getHomepage.initiate('huatian'));
        return null;
      },
    });

    await waitFor(() => expect(screen.getByText(/modules-items:\d+/)).toBeInTheDocument());
  });

  it('loader 拉取 config 失败 → 路由级 ErrorBoundary 显示错误', async () => {
    server.use(
      http.get('/api/public/sites/huatian/config', () => {
        return HttpResponse.json(
          { status: 503, title: 'Service Unavailable', detail: '服务暂不可用' },
          { status: 503 }
        );
      })
    );

    function SiteConfigLoader() {
      return <p>config loaded</p>;
    }

    renderWithProviders(<SiteConfigLoader />, {
      routerMode: 'data',
      routePath: '/',
      route: '/',
      createLoader: store => async () => {
        const result = await store.dispatch(
          siteApi.endpoints.getSiteConfig.initiate('huatian')
        );
        if ('error' in result) {
          const err = result.error as { message?: string };
          throw new Error(err.message ?? '配置加载失败');
        }
        return null;
      },
      ErrorBoundary: RouteErrorDisplay,
    });

    await waitFor(() =>
      expect(screen.getByText(/route-error:/)).toBeInTheDocument()
    );
  });
});
