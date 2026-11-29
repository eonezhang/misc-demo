import { useEffect, useRef } from 'react';
import hljs from 'highlight.js/lib/core';

const languageLoaders = {
  bash: () => import('highlight.js/lib/languages/bash'),
  java: () => import('highlight.js/lib/languages/java'),
  javascript: () => import('highlight.js/lib/languages/javascript'),
  typescript: () => import('highlight.js/lib/languages/typescript'),
  python: () => import('highlight.js/lib/languages/python'),
  json: () => import('highlight.js/lib/languages/json'),
  sql: () => import('highlight.js/lib/languages/sql'),
  xml: () => import('highlight.js/lib/languages/xml'),
  css: () => import('highlight.js/lib/languages/css'),
  yaml: () => import('highlight.js/lib/languages/yaml'),
  kotlin: () => import('highlight.js/lib/languages/kotlin'),
};

const languageAliases: Record<string, keyof typeof languageLoaders> = {
  js: 'javascript',
  ts: 'typescript',
  py: 'python',
  sh: 'bash',
  shell: 'bash',
  html: 'xml',
  yml: 'yaml',
};

const languageLoads = new Map<string, Promise<void>>();

function ensureLanguage(language: string): Promise<void> {
  if (hljs.getLanguage(language)) return Promise.resolve();

  const loader = languageLoaders[language as keyof typeof languageLoaders];
  if (!loader) return Promise.resolve();

  const existing = languageLoads.get(language);
  if (existing) return existing;

  const loading = loader()
    .then(module => {
      hljs.registerLanguage(language, module.default);
    })
    .catch(error => {
      languageLoads.delete(language);
      throw error;
    });

  languageLoads.set(language, loading);
  return loading;
}

interface ArticleBodyHtmlProps {
  sanitizedHtml: string;
  className: string;
}

export function ArticleBodyHtml({ sanitizedHtml, className }: ArticleBodyHtmlProps) {
  const bodyRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const root = bodyRef.current;
    if (!root) return;
    let cancelled = false;

    root.querySelectorAll('pre > code').forEach(code => {
      const pre = code.parentElement;
      if (!pre) return;
      if (pre.parentElement?.classList.contains('markdown-code-block')) return;

      const source = code.textContent ?? '';
      const declaredLanguage = Array.from(code.classList)
        .find(name => name.startsWith('language-'))
        ?.slice('language-'.length)
        .toLowerCase();
      const language = declaredLanguage
        ? languageAliases[declaredLanguage] ?? declaredLanguage
        : undefined;

      if (language) {
        void ensureLanguage(language)
          .then(() => {
            if (cancelled || !code.isConnected || !hljs.getLanguage(language)) return;
            // Feed the highlighter plain text, never the existing HTML.
            code.innerHTML = hljs.highlight(source, { language }).value;
          })
          .catch(() => {
            // Keep the original code readable if loading fails.
          });
      }

      const block = document.createElement('div');
      block.className = 'markdown-code-block';

      const toolbar = document.createElement('div');
      toolbar.className = 'markdown-code-toolbar';

      const toggle = document.createElement('button');
      toggle.type = 'button';
      toggle.className = 'markdown-code-toggle';
      toggle.setAttribute('aria-expanded', 'true');
      toggle.setAttribute('aria-label', '折叠代码');
      toggle.textContent = '▾';

      const label = document.createElement('span');
      label.className = 'markdown-code-language';
      label.textContent = declaredLanguage || 'text';

      const copy = document.createElement('button');
      copy.type = 'button';
      copy.className = 'markdown-code-copy';
      copy.textContent = '复制代码';

      const gutter = document.createElement('span');
      gutter.className = 'markdown-code-lines';
      gutter.setAttribute('aria-hidden', 'true');
      const lineCount = source.replace(/\n$/, '').split('\n').length;
      gutter.textContent = Array.from({ length: lineCount }, (_, i) => i + 1).join('\n');

      pre.before(block);
      block.append(toolbar, pre);
      toolbar.append(toggle, label, copy);
      pre.prepend(gutter);

      toggle.addEventListener('click', () => {
        const expanded = toggle.getAttribute('aria-expanded') === 'true';
        toggle.setAttribute('aria-expanded', String(!expanded));
        toggle.setAttribute('aria-label', expanded ? '展开代码' : '折叠代码');
        toggle.textContent = expanded ? '▸' : '▾';
        pre.hidden = expanded;
      });

      copy.addEventListener('click', async () => {
        try {
          await navigator.clipboard.writeText(source);
          copy.textContent = '已复制';
        } catch {
          copy.textContent = '复制失败';
        }
      });
    });
    return () => {
      cancelled = true;
    };
  }, [sanitizedHtml]);

  return (
    <div
      ref={bodyRef}
      className={className}
      dangerouslySetInnerHTML={{ __html: sanitizedHtml }}
    />
  );
}
