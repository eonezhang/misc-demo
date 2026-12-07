import type { PublicTopicBlock, PublicTopicView } from '@cms/components';

export function publicTopic(overrides: Partial<PublicTopicView> = {}): PublicTopicView {
  return {
    id: 1,
    slug: 'spring',
    title: '春季专题',
    summary: '专题摘要',
    coverMediaUrl: null,
    publishedAt: '2026-02-03T04:05:06Z',
    presentation: { theme: 'SITE_DEFAULT', width: 'NORMAL' },
    sections: [],
    seo: {
      effectiveTitle: '春季专题',
      effectiveDescription: '专题摘要',
      keywords: [],
      shareImageUrl: null,
    },
    ...overrides,
  };
}

export function topicBlock(overrides: Partial<PublicTopicBlock>): PublicTopicBlock {
  return { key: 'block-1', type: 'RICH_TEXT', ...overrides };
}
