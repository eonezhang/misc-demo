import { http, HttpResponse } from 'msw';
import { createMockNavigation, createMockSiteConfig } from '../fixtures/site';

export const siteHandlers = [
  http.get('/api/public/sites/:siteCode/config', ({ params }) => {
    const siteCode = String(params.siteCode);
    return HttpResponse.json({
      siteCode,
      values: createMockSiteConfig(siteCode),
      configured: { siteName: true, tagline: true },
    });
  }),
  http.get('/api/public/sites/:siteCode/navigation', ({ params }) => {
    const siteCode = String(params.siteCode);
    return HttpResponse.json(createMockNavigation([{ name: `${siteCode} 花园生活` }]));
  }),
];
