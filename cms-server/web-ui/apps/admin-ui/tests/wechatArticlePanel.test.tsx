import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { renderWithProviders, screen, server, waitFor } from './test-utils';
import { createMockStaffIdentity } from '../src/shared/mocks';
import { WechatArticlePanel } from '../src/features/wechat-article';
import type { WechatJob } from '../src/entities/wechat';
import type { PageResponse } from '../src/shared/api';

const status = (overrides: Record<string, unknown> = {}) => ({
  articleId: 101,
  articleVersion: 3,
  accountState: 'VERIFIED',
  link: {
    state: 'DRAFT_SYNCED',
    syncedVersion: 3,
    outOfDate: false,
    remoteMediaId: 'MEDIA-101',
    remoteArticleId: null,
    remoteUrl: null,
    publishStatus: 'NONE',
    publishStatusLabel: '未提交',
    publishCheckedAt: null,
    lastSyncedAt: '2026-11-30T10:00:00Z',
    lastErrorCode: null,
  },
  activeJob: null,
  publishRemaining: 3,
  capabilities: {
    canSyncDraft: true,
    canSubmitPublication: true,
    canDeleteDraft: true,
    blockedReasons: [],
  },
  ...overrides,
});

const emptyJobPage: PageResponse<WechatJob> = {
  items: [],
  total: 0,
  page: 0,
  size: 5,
  totalPages: 0,
};

const identity = () =>
  createMockStaffIdentity({
    sites: [
      {
        siteCode: 'huatian',
        siteName: '花田',
        role: 'ADMIN',
        roles: ['ADMIN'],
        permissions: ['wechat:read', 'wechat:sync', 'wechat:publish'],
      },
    ],
  });

function useStatusHandlers(panelStatus: ReturnType<typeof status>, jobs = emptyJobPage) {
  server.use(
    http.get('/api/admin/me', () => HttpResponse.json(identity())),
    http.get('/api/admin/sites/:siteCode/articles/:articleId/wechat/status', () =>
      HttpResponse.json(panelStatus)
    ),
    http.get('/api/admin/sites/:siteCode/wechat/jobs', () => HttpResponse.json(jobs))
  );
}

function jobResponse(jobId: number, state: string): WechatJob {
  return {
    jobId,
    articleId: 101,
    operation: 'SYNC_DRAFT',
    state,
    attempts: 0,
    retryOfJobId: null,
    remoteMediaId: null,
    remoteArticleId: null,
    remoteUrl: null,
    importedArticleId: null,
    publishStatus: 'NONE',
    publishStatusLabel: '未提交',
    errorCode: null,
    errorMessage: null,
    createdBy: null,
    createdAt: '2026-11-30T10:00:00Z',
    startedAt: null,
    completedAt: null,
  };
}

describe('文章公众号面板', () => {
  it('公众号草稿被修改后确认覆盖并同步', async () => {
    useStatusHandlers(status(), {
      ...emptyJobPage,
      items: [{ ...jobResponse(55, 'FAILED'), errorCode: 'WECHAT_REMOTE_DRAFT_MODIFIED' }],
      total: 1,
      totalPages: 1,
    });
    let synced: Record<string, unknown> | null = null;
    server.use(
      http.post('/api/admin/sites/:siteCode/articles/:articleId/wechat/draft-syncs', async ({ request }) => {
        synced = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json(jobResponse(56, 'PENDING'));
      })
    );

    renderWithProviders(<WechatArticlePanel articleId={101} version={3} />, {
      route: '/articles/101/edit',
      preloadedState: { currentSite: { siteCode: 'huatian' } },
    });

    const button = await screen.findByRole('button', { name: '确认覆盖并同步草稿' });
    await button.click();
    await waitFor(() => expect(synced).not.toBeNull());
    expect(synced).toMatchObject({ expectedVersion: 3, confirmOverwriteRemote: true });
    expect(await screen.findByText('公众号草稿同步任务已创建')).toBeInTheDocument();
  });

  it('提交发布必须先确认不可撤销并发给后端 confirmIrreversible', async () => {
    useStatusHandlers(status());
    let submitted: Record<string, unknown> | null = null;
    server.use(
      http.post(
        '/api/admin/sites/:siteCode/articles/:articleId/wechat/publication-submissions',
        async ({ request }) => {
          submitted = (await request.json()) as Record<string, unknown>;
          return HttpResponse.json(jobResponse(57, 'PENDING'));
        }
      )
    );
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);
    try {
      const { user } = renderWithProviders(<WechatArticlePanel articleId={101} version={3} />, {
        route: '/articles/101/edit',
        preloadedState: { currentSite: { siteCode: 'huatian' } },
      });
      const button = await screen.findByRole('button', { name: '提交公众号发布' });
      await user.click(button);
      await waitFor(() => expect(submitted).not.toBeNull());
      expect(submitted).toMatchObject({ expectedVersion: 3, confirmIrreversible: true });
      expect(confirm).toHaveBeenCalledWith('公众号发布不可修改或撤回，确认提交发布吗？');
    } finally {
      confirm.mockRestore();
    }
  });

  it('未配置凭证时只展示阻断原因而不渲染同步按钮', async () => {
    useStatusHandlers(
      status({
        accountState: 'UNCONFIGURED',
        capabilities: {
          canSyncDraft: false,
          canSubmitPublication: false,
          canDeleteDraft: false,
          blockedReasons: ['ACCOUNT_NOT_CONFIGURED'],
        },
      })
    );

    renderWithProviders(<WechatArticlePanel articleId={101} version={3} />, {
      route: '/articles/101/edit',
      preloadedState: { currentSite: { siteCode: 'huatian' } },
    });

    expect(await screen.findByText(/公众号凭证未配置/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '同步到公众号草稿' })).not.toBeInTheDocument();
  });
});
