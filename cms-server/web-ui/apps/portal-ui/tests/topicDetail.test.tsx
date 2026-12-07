import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { act } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { TopicDetailPage } from '../src/pages/topic-detail';
import { siteSelected } from '../src/entities/site';
import { renderWithProviders, screen, server, waitFor } from './test-utils';
import { publicTopic, topicBlock } from './topicFixtures';

function topicResponse(siteCode: string) {
  return publicTopic({ slug: 'spring', title: `${siteCode} 专题`, sections: [
    { key: 'hero', layout: 'SINGLE', primary: topicBlock({ type: 'HERO', title: `${siteCode} 专题正文` }) },
  ] });
}

describe('portal topic detail', () => {
  it('reads the current site and slug through RTK Query and MSW', async () => {
    server.use(http.get('/api/public/sites/huatian/topics/spring', () => HttpResponse.json(topicResponse('huatian'))));
    renderWithProviders(<TopicDetailPage />, {
      route: '/topics/spring', routePath: '/topics/:slug', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    expect(await screen.findByRole('heading', { name: 'huatian 专题正文', level: 1 })).toBeInTheDocument();
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByRole('article', { name: 'huatian 专题' })).toBeInTheDocument();
  });

  it('distinguishes a missing topic from a system failure', async () => {
    server.use(
      http.get('/api/public/sites/huatian/topics/gone', () => HttpResponse.json({ detail: 'not found' }, { status: 404 })),
      http.get('/api/public/sites/huatian/topics/broken', () => HttpResponse.json({ detail: 'database unavailable' }, { status: 503 })),
    );
    const { unmount } = renderWithProviders(<TopicDetailPage />, {
      route: '/topics/gone', routePath: '/topics/:slug', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    expect(await screen.findByRole('heading', { name: '专题不存在或已撤回' })).toBeInTheDocument();
    unmount();
    renderWithProviders(<TopicDetailPage />, {
      route: '/topics/broken', routePath: '/topics/:slug', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    expect(await screen.findByRole('heading', { name: '专题暂时无法加载' })).toBeInTheDocument();
  });

  it('does not show cached content from the previous site during a switch', async () => {
    server.use(http.get('/api/public/sites/:siteCode/topics/spring', ({ params }) => {
      const siteCode = String(params.siteCode);
      return siteCode === 'other'
        ? new Promise<Response>(resolve => setTimeout(() => resolve(HttpResponse.json(topicResponse(siteCode))), 20))
        : HttpResponse.json(topicResponse(siteCode));
    }));
    const { store } = renderWithProviders(<TopicDetailPage />, {
      route: '/topics/spring', routePath: '/topics/:slug', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    expect(await screen.findByText('huatian 专题正文')).toBeInTheDocument();
    act(() => { store.dispatch(siteSelected('other')); });
    expect(screen.queryByText('huatian 专题正文')).not.toBeInTheDocument();
    expect(screen.getByText(/正在加载专题/)).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText('other 专题正文')).toBeInTheDocument());
  });
});
