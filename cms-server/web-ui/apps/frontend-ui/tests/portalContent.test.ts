import assert from 'node:assert/strict';
import test from 'node:test';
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

test('toPortalArticle maps only real backend publication facts', () => {
  const article = toPortalArticle(source('spring', 128), '花园生活');
  assert.equal(article.id, 'spring');
  assert.equal(article.category, '花园生活');
  assert.equal(article.hot, 128);
  assert.equal(article.image, 'https://cdn.example.test/spring.jpg');
  assert.equal(article.readMinutes, undefined);
  assert.deepEqual(article.tags, ['花园']);
});

test('homepage presentation deduplicates module overlaps and derives carousel/topics from real Site data', () => {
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

  assert.equal(presentation.featuredArticle?.slug, 'featured');
  assert.deepEqual(presentation.feedArticles.map(article => article.slug), ['second', 'third']);
  assert.deepEqual(presentation.hotArticles.map(article => article.slug), ['second', 'third', 'featured']);
  assert.deepEqual(presentation.slides.map(slide => slide.slug), ['second', 'third']);
  assert.equal(presentation.articleCount, 3);
  assert.equal(presentation.topics[0].name, '花园生活');
  assert.equal(presentation.topics[0].updateText, '1 个子栏目');
});

test('missing CoverImage is represented as empty visual data rather than a demo article image', () => {
  const article = toPortalArticle(source('no-cover', 3, { coverMediaUrl: null }), '花园生活');
  assert.equal(article.image, '');
});

test('legacy collection routes build one canonical server-paginated article list URL', () => {
  assert.equal(
    articleListPath({ siteCode: 'huatian', q: '花园', sort: '-views', page: 3 }),
    '/articles?site=huatian&q=%E8%8A%B1%E5%9B%AD&sort=-views&page=3'
  );
  assert.equal(
    articleListPath({ siteCode: 'huatian', columnCode: 'garden', page: 0 }),
    '/articles?site=huatian&column=garden'
  );
  assert.equal(
    articleListPath({ siteCode: 'huatian', tagSlug: normalizePublicTagSlug('  花园时光  ') }),
    '/articles?site=huatian&tag=%E8%8A%B1%E5%9B%AD%E6%97%B6%E5%85%89'
  );
});

test('article and archive pages parse server pagination from the URL', () => {
  assert.deepEqual(parseArticleListParams(new URLSearchParams('page=3&sort=publishedAt&q=花园')), {
    columnCode: '',
    tagSlug: '',
    q: '花园',
    sort: 'publishedAt',
    page: 3,
  });
  assert.deepEqual(parseArticleListParams(new URLSearchParams('page=-2')), {
    columnCode: '',
    tagSlug: '',
    q: '',
    sort: '-publishedAt',
    page: 0,
  });
  assert.equal(clampArticleListPage(7, 3), 2);
  assert.equal(clampArticleListPage(1, 0), 0);
});
