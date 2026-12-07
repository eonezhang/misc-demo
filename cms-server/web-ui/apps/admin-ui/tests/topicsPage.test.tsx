import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { vi } from 'vitest';
import { TopicsPage } from '../src/pages/topics';
import type { AdminTopic } from '../src/entities/topic';
import { createMockStaffIdentity } from '../src/shared/mocks';
import { renderWithProviders, screen, server, waitFor, within } from './test-utils';

const ALL_PERMISSIONS = [
  'topic:readAny', 'topic:create', 'topic:delete', 'topic:withdraw', 'topic:cancelScheduledPublication',
];

function topic(overrides: Partial<AdminTopic> = {}): AdminTopic {
  return {
    id: 41,
    title: '春季专题',
    slug: 'spring',
    summary: '专题摘要',
    coverMediaId: null,
    presentation: { theme: 'SITE_DEFAULT', width: 'NORMAL' },
    sections: [],
    seo: { title: null, description: null, keywords: [], shareImageMediaId: null },
    publicationState: 'NOT_PUBLISHED',
    reviewState: 'DRAFT',
    version: 2,
    authorId: 7,
    authorUsername: 'demo-editor',
    createdAt: '2026-02-01T00:00:00Z',
    updatedAt: '2026-02-02T00:00:00Z',
    publishedAt: null,
    publishAt: null,
    submittedBy: null,
    submittedAt: null,
    submissionNote: null,
    active: true,
    publishedContent: null,
    warnings: [],
    ...overrides,
  };
}

const draft = topic();
const scheduled = topic({ id: 42, title: '预约专题', slug: 'scheduled', publicationState: 'PUBLISHED', reviewState: 'APPROVED', publishAt: '2026-03-01T08:00:00Z', version: 4 });
const published = topic({ id: 43, title: '线上专题', slug: 'published', publicationState: 'PUBLISHED', reviewState: 'APPROVED', version: 8 });
const secondPage = topic({ id: 44, title: '第二页专题', slug: 'second-page' });

function useListHandlers(permissions = ALL_PERMISSIONS) {
  server.use(
    http.get('/api/admin/me', () => HttpResponse.json(createMockStaffIdentity({
      sites: [{ siteCode: 'huatian', siteName: '花田', role: 'EDITOR', roles: ['EDITOR'], permissions }],
    }))),
    http.get('/api/admin/sites/huatian/topics', ({ request }) => {
      const page = Number(new URL(request.url).searchParams.get('page') ?? 0);
      return HttpResponse.json(page === 1
        ? { items: [secondPage], total: 21, page: 1, size: 20, totalPages: 2 }
        : { items: [draft, scheduled, published], total: 21, page: 0, size: 20, totalPages: 2 });
    }),
  );
}

function renderTopics() {
  return renderWithProviders(<TopicsPage />, {
    route: '/topics', routePath: '/topics', preloadedState: { currentSite: { siteCode: 'huatian' } },
  });
}

describe('topic list page', () => {
  it('shows the owner, publication and editing states for each topic', async () => {
    useListHandlers(['topic:readAny']);
    renderTopics();

    expect(await screen.findByRole('link', { name: '春季专题' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: '负责人' })).toBeInTheDocument();
    expect(screen.getAllByText('demo-editor')).toHaveLength(3);
    expect(screen.getAllByRole('link', { name: '编辑 / 查看' })).toHaveLength(3);
    expect(screen.queryByRole('link', { name: '新建专题' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '复制' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '删除' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '撤回上线' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '取消预约' })).not.toBeInTheDocument();
  });

  it('filters both states and resets pagination after changing the search', async () => {
    useListHandlers();
    const queries: URLSearchParams[] = [];
    server.use(http.get('/api/admin/sites/huatian/topics', ({ request }) => {
      const url = new URL(request.url);
      queries.push(url.searchParams);
      if (url.searchParams.get('page') === '1') {
        return HttpResponse.json({ items: [secondPage], total: 21, page: 1, size: 20, totalPages: 2 });
      }
      const filtered = ['publicationState', 'reviewState', 'query'].some(name => url.searchParams.has(name));
      return HttpResponse.json(filtered
        ? { items: [draft], total: 1, page: 0, size: 20, totalPages: 1 }
        : { items: [draft, scheduled, published], total: 21, page: 0, size: 20, totalPages: 2 });
    }));
    const { user } = renderTopics();
    await screen.findByRole('link', { name: '春季专题' });

    await user.click(screen.getByRole('button', { name: '下一页' }));
    await screen.findByRole('link', { name: '第二页专题' });
    await user.selectOptions(screen.getByLabelText('按发布状态筛选'), 'WITHDRAWN');
    await user.selectOptions(screen.getByLabelText('按审核状态筛选'), 'REJECTED');
    await user.type(screen.getByRole('searchbox', { name: '搜索专题' }), '春季');

    await waitFor(() => expect(queries.some(query =>
      query.get('page') === '0' && query.get('publicationState') === 'WITHDRAWN' &&
      query.get('reviewState') === 'REJECTED' && query.get('query') === '春季')).toBe(true));
    expect(queries.every(query => query.get('size') === '20')).toBe(true);
  });

  it('duplicates a topic and only deletes a draft after confirmation', async () => {
    useListHandlers();
    let duplicated = false;
    let deletedVersion: string | null = null;
    server.use(
      http.post('/api/admin/sites/huatian/topics/41/duplicate', () => {
        duplicated = true;
        return HttpResponse.json(topic({ id: 45, title: '春季专题（副本）' }));
      }),
      http.delete('/api/admin/sites/huatian/topics/41', ({ request }) => {
        deletedVersion = new URL(request.url).searchParams.get('expectedVersion');
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const confirmation = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true);
    try {
      const { user } = renderTopics();
      const row = await screen.findByRole('row', { name: /春季专题/ });
      await user.click(within(row).getByRole('button', { name: '复制' }));
      await waitFor(() => expect(duplicated).toBe(true));

      await user.click(within(row).getByRole('button', { name: '删除' }));
      expect(deletedVersion).toBeNull();
      await user.click(within(row).getByRole('button', { name: '删除' }));
      await waitFor(() => expect(deletedVersion).toBe('2'));
      expect(await screen.findByText('专题已删除')).toBeInTheDocument();
      expect(within(screen.getByRole('row', { name: /线上专题/ })).queryByRole('button', { name: '删除' })).not.toBeInTheDocument();
    } finally {
      confirmation.mockRestore();
    }
  });

  it('requires a withdrawal reason and cancels a schedule with the current version', async () => {
    useListHandlers();
    let withdrawal: Record<string, unknown> | undefined;
    let cancelledVersion: string | null = null;
    server.use(
      http.post('/api/admin/sites/huatian/topics/43/withdrawal', async ({ request }) => {
        withdrawal = await request.json() as Record<string, unknown>;
        return HttpResponse.json({ ...published, publicationState: 'WITHDRAWN', publishAt: null });
      }),
      http.delete('/api/admin/sites/huatian/topics/42/schedule', ({ request }) => {
        cancelledVersion = new URL(request.url).searchParams.get('expectedVersion');
        return HttpResponse.json({ ...scheduled, publishAt: null });
      }),
    );
    const prompt = vi.spyOn(window, 'prompt').mockReturnValueOnce('  ').mockReturnValue('  内容已过期  ');
    try {
      const { user } = renderTopics();
      const onlineRow = await screen.findByRole('row', { name: /线上专题/ });
      await user.click(within(onlineRow).getByRole('button', { name: '撤回上线' }));
      expect(withdrawal).toBeUndefined();
      await user.click(within(onlineRow).getByRole('button', { name: '撤回上线' }));
      await waitFor(() => expect(withdrawal).toEqual({ expectedVersion: 8, reason: '内容已过期' }));

      const scheduledRow = screen.getByRole('row', { name: /预约专题/ });
      await user.click(within(scheduledRow).getByRole('button', { name: '取消预约' }));
      await waitFor(() => expect(cancelledVersion).toBe('4'));
      expect(await screen.findByText('预约已取消')).toBeInTheDocument();
    } finally {
      prompt.mockRestore();
    }
  });
});
