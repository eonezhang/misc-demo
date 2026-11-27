import type { RawArticleResponse } from '../../../entities/article/lib/normalize';

export function createMockRawArticle(overrides: Partial<RawArticleResponse> = {}): RawArticleResponse {
  return {
    id: 101,
    slug: 'spring-garden',
    title: '春日花园笔记',
    summary: '记录种下第一颗种子的清晨',
    bodyMarkdown: '## 第一节\n\n花田清晨。',
    bodyHtml: '<h2>第一节</h2><p>花田清晨。</p>',
    coverMediaId: 12,
    coverMediaUrl: '/uploads/huatian/202611/cover.jpg',
    accessPolicy: 'FREE',
    columnId: 3,
    tags: [{ id: 1, name: '花园时光' }],
    seo: { title: 'SEO 标题', description: 'SEO 描述', keywords: ['花园', '生活'] },
    publicationState: 'NOT_PUBLISHED',
    reviewState: 'DRAFT',
    publishAt: null,
    hasActiveRevision: true,
    slugImmutable: false,
    version: 1,
    authorId: 7,
    authorUsername: 'demo-editor',
    lastModifiedBy: 'demo-editor',
    createdAt: '2026-11-24T10:00:00Z',
    updatedAt: '2026-11-24T10:00:00Z',
    submission: null,
    warnings: [],
    ...overrides,
  };
}
