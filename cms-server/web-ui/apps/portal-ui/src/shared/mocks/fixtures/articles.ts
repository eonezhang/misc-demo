import type { PublicArticleDetail, PublicArticleSummary } from '../../../entities/article/model/types';

export function createMockArticleSummary(overrides: Partial<PublicArticleSummary> = {}): PublicArticleSummary {
  return {
    slug: 'spring-garden',
    title: '春日花园笔记',
    summary: '记录种下第一颗种子的清晨',
    columnCode: 'garden',
    tags: [{ id: 1, name: '花园' }],
    publishedAt: '2026-11-24T12:30:00Z',
    views: 128,
    accessPolicy: 'FREE',
    coverMediaUrl: '/uploads/huatian/202611/cover.jpg',
    ...overrides,
  };
}

export function createMockArticleDetail(overrides: Partial<PublicArticleDetail> = {}): PublicArticleDetail {
  return {
    slug: 'spring-garden',
    title: '春日花园笔记',
    summary: '记录种下第一颗种子的清晨',
    preview: '春天来了，我在花园里种下第一颗种子。',
    bodyMarkdown: '## 第一节\n\n春天来了。',
    bodyHtml: '<h2>第一节</h2><p>春天来了。</p>',
    columnCode: 'garden',
    columnName: '花园生活',
    tags: [{ id: 1, name: '花园' }],
    publishedAt: '2026-11-24T12:30:00Z',
    views: 128,
    accessPolicy: 'FREE',
    coverMediaUrl: '/uploads/huatian/202611/cover.jpg',
    seo: {
      title: '春日花园笔记',
      description: '记录种下第一颗种子的清晨',
      keywords: ['花园', '春天'],
      shareImageUrl: null,
      effectiveTitle: '春日花园笔记',
      effectiveDescription: '记录种下第一颗种子的清晨',
    },
    ...overrides,
  };
}
