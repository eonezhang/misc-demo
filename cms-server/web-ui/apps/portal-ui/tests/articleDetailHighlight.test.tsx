import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { expect, it } from 'vitest';
import { ArticleDetailView } from '../src/pages/article-detail/ui/ArticleDetailView';
import type { PublicArticleDetail } from '../src/entities/article';

const article: PublicArticleDetail = {
  slug: 'java-example',
  title: 'Java Example',
  summary: 'Example article',
  preview: 'Preview',
  bodyHtml: '<pre><code class="language-java">int n = 1;</code></pre>',
  columnCode: 'tech',
  columnName: 'Technology',
  tags: [],
  publishedAt: '2026-01-01T00:00:00Z',
  views: 0,
  accessPolicy: 'FREE',
  coverMediaUrl: null,
  seo: {
    title: null,
    description: null,
    keywords: [],
    shareImageUrl: null,
    effectiveTitle: null,
    effectiveDescription: null,
  },
};

it('highlights tagged code in the public article body', async () => {
  const { container } = render(
    <MemoryRouter>
      <ArticleDetailView article={article} relatedArticles={[]} loading={false} error={null} />
    </MemoryRouter>,
  );

  await waitFor(() =>
    expect(container.querySelector('.article-prose pre code .hljs-type')?.textContent).toBe('int'),
  );
});

it('keeps the paywall when subscribed content has no body', () => {
  render(
    <MemoryRouter>
      <ArticleDetailView
        article={{ ...article, accessPolicy: 'SUBSCRIBED', bodyHtml: undefined }}
        relatedArticles={[]}
        loading={false}
        error={null}
      />
    </MemoryRouter>,
  );

  expect(screen.getByText('本文为订阅读者内容')).toBeInTheDocument();
  expect(screen.queryByText('正文暂时不可用')).not.toBeInTheDocument();
});