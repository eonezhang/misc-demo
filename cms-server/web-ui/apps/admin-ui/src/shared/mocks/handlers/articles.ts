import { http, HttpResponse } from 'msw';
import { createMockRawArticle } from '../fixtures/articles';

export const articleHandlers = [
  http.get('/api/admin/sites/:siteCode/review-queue', ({ params }) => {
    const siteCode = String(params.siteCode);
    const items = [
      createMockRawArticle({
        id: 101,
        title: `${siteCode} 春日花园笔记`,
      }),
    ];
    return HttpResponse.json({
      items,
      total: items.length,
      page: 0,
      size: 20,
      totalPages: 1,
    });
  }),
  http.get('/api/admin/sites/:siteCode/articles/:articleId', ({ params }) => {
    const siteCode = String(params.siteCode);
    const articleId = Number(params.articleId);
    return HttpResponse.json(
      createMockRawArticle({
        id: articleId,
        title: `${siteCode} 文章 #${articleId}`,
      })
    );
  }),
  http.put('/api/admin/sites/:siteCode/articles/:articleId', async ({ params, request }) => {
    const articleId = Number(params.articleId);
    const body = (await request.json()) as { title?: string; summary?: string; bodyMarkdown?: string; expectedVersion?: number };
    return HttpResponse.json(
      createMockRawArticle({
        id: articleId,
        title: body.title ?? '已更新标题',
        summary: body.summary ?? '已更新摘要',
        bodyMarkdown: body.bodyMarkdown ?? '',
        version: (body.expectedVersion ?? 1) + 1,
      })
    );
  }),
];
