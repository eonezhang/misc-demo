import { describe, expect, it } from 'vitest';
import {
  buildHomepagePresentation,
  toPortalArticle,
  type PortalArticleSource,
} from '../src/entities/content';
import { articleListPath, normalizePublicTagSlug } from '../src/entities/article/lib/format';
import {
  clampArticleListPage,
  parseArticleListParams,
} from '../src/pages/articles/model/articleListParams';

const source = (slug: string, views: number, overrides: Partial<PortalArticleSource> = {}): PortalArticleSource => ({
  slug,
  title: `文章 ${slug}`,
  summary: `摘要 ${slug}`,
  columnCode: 'garden',
  tags: [{ id: 1, name: '花园' }],
  publishedAt: '2026-11-24T12:30:00Z',
  views,
  accessPolicy: 'FREE',
  coverMediaUrl: `https://cdn.example.test/${slug}.jpg`,
  ...overrides,
});

describe('portal content', () => {
  it('maps only real backend publication facts', () => {
    const article = toPortalArticle(source('spring', 128), '花园生活');
    expect(article.id).toBe('spring');
    expect(article.category).toBe('花园生活');
    expect(article.hot).toBe(128);
    expect(article.image).toBe('https://cdn.example.test/spring.jpg');
    expect(article.readMinutes).toBeUndefined();
    expect(article.tags).toEqual(['花园']);
  });

  it('deduplicates module overlaps and derives carousel and topics from site data', () => {
    const presentation = buildHomepagePresentation(
      {
        modules: [
          {
            type: 'FEATURED',
            items: [source('featured', 20)],
          },
          {
            type: 'LATEST',
            items: [source('featured', 20), source('second', 80), source('third', 50)],
          },
        ],
      },
      [
        { code: 'garden', name: '花园生活', children: [{ code: 'plants', name: '植物观察' }] },
        { code: 'city', name: '城市漫游' },
      ],
      code => (code === 'garden' ? '花园生活' : code)
    );

    expect(presentation.featuredArticle?.slug).toBe('featured');
    expect(presentation.feedArticles.map(article => article.slug)).toEqual(['second', 'third']);
    expect(presentation.hotArticles.map(article => article.slug)).toEqual([
      'second',
      'third',
      'featured',
    ]);
    expect(presentation.slides.map(slide => slide.slug)).toEqual(['second', 'third']);
    expect(presentation.articleCount).toBe(3);
    expect(presentation.topics[0].name).toBe('花园生活');
    expect(presentation.topics[0].updateText).toBe('1 个子栏目');
  });

  it('represents a missing cover image as empty visual data', () => {
    const article = toPortalArticle(source('no-cover', 3, { coverMediaUrl: null }), '花园生活');
    expect(article.image).toBe('');
  });

  it('builds canonical server-paginated article list URLs', () => {
    expect(articleListPath({ siteCode: 'huatian', q: '花园', sort: '-views', page: 3 })).toBe(
      '/articles?site=huatian&q=%E8%8A%B1%E5%9B%AD&sort=-views&page=3'
    );
    expect(articleListPath({ siteCode: 'huatian', columnCode: 'garden', page: 0 })).toBe(
      '/articles?site=huatian&column=garden'
    );
    expect(
      articleListPath({ siteCode: 'huatian', tagSlug: normalizePublicTagSlug('  花园时光  ') })
    ).toBe('/articles?site=huatian&tag=%E8%8A%B1%E5%9B%AD%E6%97%B6%E5%85%89');
  });

  it('parses and clamps server pagination from the URL', () => {
    expect(parseArticleListParams(new URLSearchParams('page=3&sort=publishedAt&q=花园'))).toEqual({
      columnCode: '',
      tagSlug: '',
      q: '花园',
      sort: 'publishedAt',
      page: 3,
    });
    expect(parseArticleListParams(new URLSearchParams('page=-2'))).toEqual({
      columnCode: '',
      tagSlug: '',
      q: '',
      sort: '-publishedAt',
      page: 0,
    });
    expect(clampArticleListPage(7, 3)).toBe(2);
    expect(clampArticleListPage(1, 0)).toBe(0);
  });
});
