import { http, HttpResponse } from 'msw';
import { createMockArticleDetail, createMockArticleSummary } from '../fixtures/articles';

export const articleHandlers = [
  http.get('/api/public/sites/:siteCode/articles', ({ params }) => {
    const siteCode = String(params.siteCode);
    const items = [
      createMockArticleSummary({ slug: 'spring-garden', title: `${siteCode} 春日花园笔记` }),
      createMockArticleSummary({ slug: 'city-walk', title: `${siteCode} 城市漫步`, columnCode: 'city', views: 256 }),
    ];
    return HttpResponse.json({ items, total: items.length, page: 0, size: 20, totalPages: 1 });
  }),
  http.get('/api/public/sites/:siteCode/articles/:slug', ({ params }) => {
    const siteCode = String(params.siteCode);
    const slug = String(params.slug);
    return HttpResponse.json(createMockArticleDetail({ slug, title: `${siteCode} ${slug}` }));
  }),
];
