import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { renderWithProviders, screen, server, waitFor } from './test-utils';
import { createMockStaffIdentity } from '../src/shared/mocks';
import { WechatPage } from '../src/pages/wechat';

const account = {
  siteCode: 'huatian',
  configured: true,
  enabled: true,
  appIdMasked: 'wx12****cdef',
  defaultAuthor: '编辑部',
  commentEnabled: true,
  onlyFansCanComment: false,
  lastVerifiedAt: null,
  lastVerificationErrorCode: null,
  version: 0,
  publishLimit: 4,
  publishUsed: 1,
  publishRemaining: 3,
};

const identity = () =>
  createMockStaffIdentity({
    sites: [
      {
        siteCode: 'huatian',
        siteName: '花田',
        role: 'ADMIN',
        roles: ['ADMIN'],
        permissions: [
          'wechat:read',
          'wechat:sync',
          'wechat:publish',
          'wechat:import',
          'wechat:accountManage',
        ],
      },
    ],
  });

function useCommonHandlers() {
  server.use(
    http.get('/api/admin/me', () => HttpResponse.json(identity())),
    http.get('/api/admin/sites/:siteCode/wechat/account', () => HttpResponse.json(account)),
    http.get('/api/admin/sites/:siteCode/columns', () => HttpResponse.json({ items: [] }))
  );
}

describe('公众号管理页', () => {
  it('加载账号设置并按当前版本提交保存与验证', async () => {
    useCommonHandlers();
    let saved: Record<string, unknown> | null = null;
    server.use(
      http.put('/api/admin/sites/:siteCode/wechat/account/settings', async ({ request }) => {
        saved = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({ ...account, version: 1, defaultAuthor: '新署名' });
      }),
      http.post('/api/admin/sites/:siteCode/wechat/account/verifications', () =>
        HttpResponse.json({ verified: true, checkedAt: '2026-11-30T10:00:00Z', errorCode: null, message: null })
      )
    );

    const { user } = renderWithProviders(<WechatPage />, {
      route: '/wechat-account',
      preloadedState: { currentSite: { siteCode: 'huatian' } },
    });

    expect(await screen.findByText('已绑定')).toBeInTheDocument();
    expect(screen.getByDisplayValue('编辑部')).toBeInTheDocument();
    await user.clear(screen.getByLabelText('默认作者'));
    await user.type(screen.getByLabelText('默认作者'), '新署名');
    await user.click(screen.getByRole('button', { name: '保存设置' }));

    await waitFor(() => expect(saved).not.toBeNull());
    expect(saved).toMatchObject({ expectedVersion: 0, defaultAuthor: '新署名', enabled: true });
    expect(await screen.findByText('公众号设置已保存')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: '验证凭证' }));
    expect(await screen.findByText('公众号凭证验证通过')).toBeInTheDocument();
  });

  it('从公众号草稿箱导入文章时提交来源、ID 与可选 slug', async () => {
    useCommonHandlers();
    server.use(
      http.get('/api/admin/sites/:siteCode/wechat/remote-articles', () =>
        HttpResponse.json({
          items: [
            {
              source: 'DRAFT',
              sourceId: 'MEDIA-00000001',
              title: '公众号原文',
              author: '作者',
              digest: '摘要',
              coverUrl: null,
              updatedAt: '2026-11-30T09:00:00Z',
              imported: false,
              importedArticleId: null,
              remoteUrl: null,
            },
          ],
          total: 1,
          page: 0,
          size: 20,
          totalPages: 1,
        })
      )
    );
    let imported: Record<string, unknown> | null = null;
    server.use(
      http.post('/api/admin/sites/:siteCode/wechat/imports', async ({ request }) => {
        imported = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({
          jobId: 77,
          articleId: 0,
          operation: 'IMPORT_ARTICLE',
          state: 'PENDING',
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
        });
      })
    );

    const { user } = renderWithProviders(<WechatPage />, {
      route: '/wechat-account?tab=import',
      preloadedState: { currentSite: { siteCode: 'huatian' } },
    });

    expect(await screen.findByText('公众号原文')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: '导入' }));
    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('公众号原文');
    await user.type(screen.getByLabelText('Slug（可选）'), 'imported-post');
    await user.click(screen.getByRole('button', { name: '开始导入' }));

    await waitFor(() => expect(imported).not.toBeNull());
    expect(imported).toMatchObject({ source: 'DRAFT', sourceId: 'MEDIA-00000001', slug: 'imported-post' });
    expect(await screen.findByText('导入任务已创建，完成后可在文章草稿中查看')).toBeInTheDocument();
  });

  it('重试被远端修改阻塞的任务时携带覆盖确认', async () => {
    useCommonHandlers();
    server.use(
      http.get('/api/admin/sites/:siteCode/wechat/jobs', () =>
        HttpResponse.json({
          items: [
            {
              jobId: 88,
              articleId: 101,
              operation: 'SYNC_DRAFT',
              state: 'FAILED',
              attempts: 1,
              retryOfJobId: null,
              remoteMediaId: 'MEDIA-101',
              remoteArticleId: null,
              remoteUrl: null,
              importedArticleId: null,
              publishStatus: 'NONE',
              publishStatusLabel: '未提交',
              errorCode: 'WECHAT_REMOTE_DRAFT_MODIFIED',
              errorMessage: '公众号草稿已被修改',
              createdBy: null,
              createdAt: '2026-11-30T10:00:00Z',
              startedAt: null,
              completedAt: '2026-11-30T10:00:05Z',
            },
          ],
          total: 1,
          page: 0,
          size: 20,
          totalPages: 1,
        })
      )
    );
    let retried: Record<string, unknown> | null = null;
    server.use(
      http.post('/api/admin/sites/:siteCode/wechat/jobs/:jobId/retries', async ({ request }) => {
        retried = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({
          jobId: 89,
          articleId: 101,
          operation: 'SYNC_DRAFT',
          state: 'PENDING',
          attempts: 0,
          retryOfJobId: 88,
          remoteMediaId: null,
          remoteArticleId: null,
          remoteUrl: null,
          importedArticleId: null,
          publishStatus: 'NONE',
          publishStatusLabel: '未提交',
          errorCode: null,
          errorMessage: null,
          createdBy: null,
          createdAt: '2026-11-30T10:01:00Z',
          startedAt: null,
          completedAt: null,
        });
      })
    );
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);
    try {
      const { user } = renderWithProviders(<WechatPage />, {
        route: '/wechat-account?tab=jobs',
        preloadedState: { currentSite: { siteCode: 'huatian' } },
      });
      expect(await screen.findByText('WECHAT_REMOTE_DRAFT_MODIFIED')).toBeInTheDocument();
      await user.click(screen.getByRole('button', { name: '重试' }));
      await waitFor(() => expect(retried).not.toBeNull());
      expect(retried).toMatchObject({ confirmUnknownResult: false, confirmOverwriteRemote: true });
      expect(confirm).toHaveBeenCalledWith('公众号草稿已被修改，确认覆盖公众号侧内容并重试吗？');
    } finally {
      confirm.mockRestore();
    }
  });
});
