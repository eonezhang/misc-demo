import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter } from 'react-router-dom';
import { TopicRenderer } from '@cms/components';
import { describe, expect, it, vi } from 'vitest';
import { publicTopic, topicBlock } from './topicFixtures';

const blocks = [
  topicBlock({ key: 'hero', type: 'HERO', title: '春日特刊', description: '主视觉描述', imageUrl: 'https://media.test/hero.jpg', imageAlt: '春日花园', links: [{ label: '开始阅读', target: '/articles/spring' }] }),
  topicBlock({ key: 'text', type: 'RICH_TEXT', heading: '编辑寄语', bodyHtml: '<p>服务端净化后的正文</p>' }),
  topicBlock({ key: 'media', type: 'MEDIA', heading: '现场', items: [
    { kind: 'IMAGE', url: 'https://media.test/photo.jpg', alt: '花田', caption: '花田图片', link: { label: '查看', target: '/articles/photo' } },
    { kind: 'VIDEO', url: 'https://media.test/movie.mp4', alt: '春日视频' },
  ] }),
  topicBlock({ key: 'articles', type: 'ARTICLE_LIST', heading: '相关文章', articles: [{ slug: 'spring-story', title: '春日故事', summary: '文章摘要', coverMediaUrl: 'https://media.test/article.jpg' }] }),
  topicBlock({ key: 'promotion', type: 'PROMOTION', heading: '精选推荐', cards: [{ title: '春日手册', description: '限量印刷', imageUrl: 'https://media.test/card.jpg', alt: '手册封面', displayPrice: '¥39（展示价格）', link: { label: '了解更多', target: 'https://shop.example.test/spring' } }] }),
  topicBlock({ key: 'actions', type: 'ACTION_GROUP', heading: '继续探索', links: [{ label: '联系编辑', target: '/contact' }] }),
];

describe('public topic renderer', () => {
  it('renders all six content block types through the shared renderer', () => {
    const html = renderToStaticMarkup(<MemoryRouter><TopicRenderer topic={publicTopic({ sections: [
      { key: 'section-1', layout: 'SINGLE', primary: blocks[0] },
      { key: 'section-2', layout: 'SPLIT', primary: blocks[1], secondary: blocks[2] },
      { key: 'section-3', layout: 'SINGLE', primary: blocks[3] },
      { key: 'section-4', layout: 'SPLIT', primary: blocks[4], secondary: blocks[5] },
    ] })} /></MemoryRouter>);

    expect(html).toContain('春日特刊');
    expect(html).toContain('服务端净化后的正文');
    expect(html).toContain('<video');
    expect(html).toContain('controls');
    expect(html).toContain('春日故事');
    expect(html).toContain('/articles/spring-story');
    expect(html).toContain('¥39（展示价格）');
    expect(html).toContain('noopener noreferrer');
    expect(html).toContain('topic-section-split');
    expect(html).toContain('联系编辑');
  });

  it('reports unknown block types during development and omits empty article blocks', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});
    try {
      const html = renderToStaticMarkup(<TopicRenderer topic={publicTopic({ sections: [
        { key: 'empty', layout: 'SINGLE', primary: topicBlock({ type: 'ARTICLE_LIST', heading: '不应出现', articles: [] }) },
        { key: 'future', layout: 'SINGLE', primary: topicBlock({ type: 'FUTURE_BLOCK', heading: '未知块不应出现' }) },
      ] })} />);
      expect(html).not.toContain('不应出现');
      expect(html).not.toContain('未知块不应出现');
      expect(warn).toHaveBeenCalledWith('[TopicRenderer] 跳过未知内容块类型：%s', 'FUTURE_BLOCK');
    } finally {
      warn.mockRestore();
    }
  });
});
