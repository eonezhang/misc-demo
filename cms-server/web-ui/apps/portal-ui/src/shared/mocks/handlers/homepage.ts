import { http, HttpResponse } from 'msw';
import { createMockArticleSummary } from '../fixtures/articles';

export const homepageHandlers = [
  http.get('/api/public/sites/:siteCode/homepage', ({ params }) => {
    const siteCode = String(params.siteCode);
    return HttpResponse.json({
      modules: [
        {
          type: 'FEATURED',
          items: [createMockArticleSummary({ slug: 'featured-story', title: `${siteCode} 精选故事`, views: 500, banner: true })],
        },
        {
          type: 'LATEST',
          items: [
            createMockArticleSummary({ slug: 'featured-story', title: `${siteCode} 精选故事`, views: 500 }),
            createMockArticleSummary({ slug: 'city-walk', title: `${siteCode} 城市漫步`, columnCode: 'city', views: 256 }),
          ],
        },
      ],
    });
  }),
];
