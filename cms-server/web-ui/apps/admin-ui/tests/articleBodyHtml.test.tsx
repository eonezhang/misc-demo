import { render } from '@testing-library/react';
import { expect, it } from 'vitest';
import { ArticleBodyHtml } from '@cms/ui';

it('highlights only supported fenced code and keeps escaped markup as text', () => {
  const { container } = render(
    <ArticleBodyHtml
      className="article-prose"
      sanitizedHtml={[
        '<pre><code class="language-java">int n = 1; // &lt;img src=x&gt;</code></pre>',
        '<pre><code class="language-unknown">int n = 1;</code></pre>',
        '<pre><code>int n = 1;</code></pre>',
        '<p><code class="language-java">int</code></p>',
      ].join('')}
    />,
  );
  const [java, unknown, unmarked, inline] = container.querySelectorAll('code');

  expect(java.querySelector('.hljs-type')?.textContent).toBe('int');
  expect(java.textContent).toBe('int n = 1; // <img src=x>');
  expect(java.querySelector('img')).toBeNull();
  expect(unknown.childElementCount).toBe(0);
  expect(unmarked.childElementCount).toBe(0);
  expect(inline.childElementCount).toBe(0);
});
