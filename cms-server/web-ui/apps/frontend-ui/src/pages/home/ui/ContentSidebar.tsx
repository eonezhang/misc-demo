import React from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow } from '../../../shared/ui';
import type { ShowcaseArticle } from '../../../entities/content';

interface ContentSidebarProps {
  hotArticles: ShowcaseArticle[];
}

export const ContentSidebar: React.FC<ContentSidebarProps> = ({ hotArticles }) => {
  return (
    <aside className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-1 gap-[var(--spacing-16)] lg:sticky lg:top-[calc(var(--spacing)*96)] select-none">
      <div className="p-[calc(var(--spacing)*22)] rounded-xl bg-aux-pink text-ink border border-transparent">
        <Eyebrow className="text-aux-pink-ink">Join 知间</Eyebrow>
        <h3 className="text-[calc(var(--spacing)*17)] font-bold text-aux-pink-ink mb-[var(--spacing-12)]">收藏你喜欢的内容</h3>
        <p className="text-md text-ink-secondary leading-relaxed mb-[var(--spacing-16)]">
          登录后可以保存文章、跟进专题，下次接着读。
        </p>
        <Link
          to="/login"
          className="inline-flex items-center justify-center min-h-[var(--button-height-sm)] px-[var(--button-padding-x-sm)] rounded-[var(--button-radius)] bg-accent text-on-accent text-sm font-bold shadow-accent hover:bg-accent-hover transition-colors"
        >
          登录并收藏
        </Link>
      </div>

      <div className="p-[calc(var(--spacing)*22)] rounded-xl bg-surface border border-border-subtle">
        <h3 className="text-[calc(var(--spacing)*17)] font-bold text-ink mb-[var(--spacing-14)]">本周热门</h3>
        <ol className="list-none p-[calc(var(--spacing)*0)] m-[calc(var(--spacing)*0)] grid gap-[var(--spacing-14)]">
          {hotArticles.slice(0, 3).map((article, index) => (
            <li key={article.id} className="grid grid-cols-[calc(var(--spacing)*25)_1fr] gap-[var(--spacing-8)] text-md items-start">
              <span className="font-display text-accent tabular-nums">
                {String(index + 1).padStart(2, '0')}
              </span>
              <Link
                to={`/articles/${article.slug}`}
                className="text-ink hover:text-accent transition-colors leading-normal"
              >
                {article.title}
              </Link>
            </li>
          ))}
        </ol>
      </div>

      <div className="sm:col-span-2 md:col-span-1 p-[calc(var(--spacing)*22)] rounded-xl bg-aux-mint text-ink border border-transparent">
        <h3 className="text-[calc(var(--spacing)*17)] font-bold text-ink mb-[var(--spacing-12)]">阅读提示</h3>
        <p className="text-md text-ink-secondary leading-relaxed">
          在“图文”和“纯文字”之间切换，列表的筛选和排序会保留。
        </p>
      </div>
    </aside>
  );
};
