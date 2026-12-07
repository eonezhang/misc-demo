import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { TopicReviewsPage } from '../src/pages/topic-reviews';
import type { AdminTopic } from '../src/entities/topic';
import { createMockStaffIdentity } from '../src/shared/mocks';
import { renderWithProviders, screen, server, waitFor } from './test-utils';

const pending: AdminTopic = {
  id: 51,
  title: '待审专题',
  slug: 'pending',
  summary: '专题摘要',
  coverMediaId: null,
  presentation: { theme: 'SITE_DEFAULT', width: 'NORMAL' },
  sections: [],
  seo: { title: null, description: null, keywords: [], shareImageMediaId: null },
  publicationState: 'NOT_PUBLISHED',
  reviewState: 'IN_REVIEW',
  version: 4,
  authorId: 7,
    authorUsername: 'demo-editor',
  createdAt: '2026-02-01T00:00:00Z',
  updatedAt: '2026-02-02T00:00:00Z',
  publishedAt: null,
  publishAt: null,
  submittedBy: 7,
  submittedAt: '2026-02-02T01:00:00Z',
  submissionNote: '请检查页面结构',
  active: true,
  publishedContent: null,
  warnings: [{ code: 'MEDIA_NOT_FOUND', referenceId: 81 }],
};

function reviewerSession(accountId = 9, permissions = ['topic:readAny', 'topic:approve', 'topic:reject']) {
  return createMockStaffIdentity({
    staffAccountId: accountId,
    sites: [{ siteCode: 'huatian', siteName: '花田', role: 'AUDITOR', roles: ['AUDITOR'], permissions }],
  });
}

function useReviewHandlers(topic = pending, accountId = 9) {
  server.use(
    http.get('/api/admin/me', () => HttpResponse.json(reviewerSession(accountId))),
    http.get('/api/admin/sites/huatian/topic-reviews', () => HttpResponse.json({ items: [topic], total: 1, page: 0, size: 20, totalPages: 1 })),
    http.get('/api/admin/sites/huatian/topics/51/preview', () => HttpResponse.json({ ...topic, publishedAt: null, seo: { effectiveTitle: topic.title, effectiveDescription: topic.summary, keywords: [] } })),
    http.get('/api/admin/sites/huatian/topics/51/diff', () => HttpResponse.json({
      titleChanged: true, seoChanged: false, sectionCountBefore: 1, sectionCountAfter: 2,
      sectionOrderBefore: ['section-live'], sectionOrderAfter: ['section-draft', 'section-live'],
      blocks: [{ key: 'hero-1', type: 'HERO', position: '1.1', change: 'CONTENT_AND_REFERENCES' }],
      published: null, revision: topic,
    })),
    http.get('/api/admin/sites/huatian/topics/51/records', () => HttpResponse.json([])),
  );
}

function installDialogMethods() {
  HTMLDialogElement.prototype.showModal = function showModal() { this.open = true; };
  HTMLDialogElement.prototype.close = function close() { this.open = false; };
}

function renderReviews() {
  return renderWithProviders(<TopicReviewsPage />, {
    route: '/topic-reviews', preloadedState: { currentSite: { siteCode: 'huatian' } },
  });
}

describe('topic review workspace', () => {
  it('loads the saved revision preview and diff, then schedules publication and restores focus', async () => {
    installDialogMethods();
    useReviewHandlers();
    let review: Record<string, unknown> | null = null;
    server.use(http.post('/api/admin/sites/huatian/topics/51/review', async ({ request }) => {
      review = await request.json() as Record<string, unknown>;
      return HttpResponse.json({ ...pending, publicationState: 'NOT_PUBLISHED', reviewState: 'APPROVED', version: 5 });
    }));
    const { user } = renderReviews();

    const opener = await screen.findByRole('button', { name: '打开审核' });
    await user.click(opener);
    expect(await screen.findByRole('dialog', { name: '专题审核详情' })).toBeInTheDocument();
    expect(await screen.findByText('标题变化：是 · SEO 变化：否')).toBeInTheDocument();
    expect(screen.getByText('Section 顺序：section-live → section-draft → section-live')).toBeInTheDocument();
    expect(screen.getByText('1.1 · HERO · 内容或引用已变化')).toBeInTheDocument();
    expect(screen.getByRole('alert')).toHaveTextContent('媒体引用 #81 不存在或已停用');
    expect(screen.getByLabelText('待审内容预览')).toHaveAttribute('data-preview-width', '100%');
    expect(screen.getByRole('button', { name: '关闭审核' })).toHaveFocus();

    await user.type(screen.getByLabelText(/留空立即发布/), '2026-03-01T02:03');
    await user.click(screen.getByRole('button', { name: '确认通过并预约发布' }));

    await waitFor(() => expect(review).toEqual({ expectedVersion: 4, decision: 'APPROVE', publishAt: new Date('2026-03-01T02:03').toISOString() }));
    expect(await screen.findByText('审核通过，预约发布已登记')).toBeInTheDocument();
    await waitFor(() => expect(opener).toHaveFocus());
  });

  it('shows structured block changes, reference warnings, and a mobile preview', async () => {
    installDialogMethods();
    useReviewHandlers();
    const { user } = renderReviews();

    await user.click(await screen.findByRole('button', { name: '打开审核' }));
    await user.selectOptions(await screen.findByLabelText('审核预览宽度'), '375px');

    expect(screen.getByLabelText('待审内容预览')).toHaveAttribute('data-preview-width', '375px');
  });

  it('requires a rejection reason before posting the review', async () => {
    installDialogMethods();
    useReviewHandlers();
    let reviews = 0;
    server.use(http.post('/api/admin/sites/huatian/topics/51/review', async ({ request }) => {
      reviews += 1;
      return HttpResponse.json({ ...pending, reviewState: 'REJECTED', reason: (await request.json() as { reason?: string }).reason });
    }));
    const { user } = renderReviews();

    await user.click(await screen.findByRole('button', { name: '打开审核' }));
    await user.click(screen.getByRole('radio', { name: '打回' }));
    await user.click(screen.getByRole('button', { name: '确认打回' }));
    expect(await screen.findByText('打回时必须填写理由')).toBeInTheDocument();
    expect(reviews).toBe(0);

    await user.type(screen.getByLabelText('打回理由'), '  请补充可靠来源  ');
    await user.click(screen.getByRole('button', { name: '确认打回' }));
    await waitFor(() => expect(reviews).toBe(1));
    expect(await screen.findByText('专题已打回修改')).toBeInTheDocument();
  });

  it('disables approval and rejection for the author or submitter', async () => {
    installDialogMethods();
    useReviewHandlers(pending, 7);
    const { user } = renderReviews();

    expect(await screen.findByText('本人负责或提交，不可审核')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: '打开审核' }));
    expect(await screen.findByText('系统禁止自审', { exact: false })).toHaveTextContent('系统禁止自审');
    expect(screen.getByRole('button', { name: '确认通过并立即发布' })).toBeDisabled();
    await user.click(screen.getByRole('radio', { name: '打回' }));
    expect(screen.getByRole('button', { name: '确认打回' })).toBeDisabled();
  });
});
