import React, { useMemo } from 'react';
import { Link } from 'react-router-dom';
import type { ShowcaseArticle } from '../../../entities/content';
import { Eyebrow, CountPill, Pagination, StatePanel, Tag, categoryToTagTone } from '../../../shared/ui';

interface ArchiveViewProps {
  articles: ShowcaseArticle[];
  total: number;
  page: number;
  totalPages: number;
  sortOrder: 'desc' | 'asc';
  loading: boolean;
  onSortChange: (sortOrder: 'desc' | 'asc') => void;
  onPageChange: (page: number) => void;
}

interface MonthGroup {
  key: string;
  label: string;
  items: ShowcaseArticle[];
}

export const ArchiveView: React.FC<ArchiveViewProps> = ({
  articles,
  total,
  page,
  totalPages,
  sortOrder,
  loading,
  onSortChange,
  onPageChange,
}) => {
  const groups = useMemo(() => {
    const monthMap = new Map<string, ShowcaseArticle[]>();
    for (const article of articles) {
      if (!article.publishedAt) continue;
      const published = new Date(article.publishedAt);
      const month = String(published.getUTCMonth() + 1).padStart(2, '0');
      const year = published.getUTCFullYear();
      const key = `${year}-${month}`;
      const group = monthMap.get(key) ?? [];
      group.push(article);
      monthMap.set(key, group);
    }

    return [...monthMap.entries()].map<MonthGroup>(([key, items]) => {
      const [year, month] = key.split('-');
      return { key, label: `${year} 年 ${month} 月`, items };
    });
  }, [articles]);

  return (
    <div className="shell page-shell">
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">文章归档</span>
      </nav>

      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>Archive</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            文章归档
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            按发布时间翻阅本站已上线的每一篇文章。
          </p>
        </div>
        <CountPill>{total} 篇文章</CountPill>
      </div>

      <div className="flex items-center justify-between gap-[calc(var(--spacing)*16)] my-[calc(var(--spacing)*28)]">
        <span className="text-xs text-ink-tertiary tabular-nums">
          {total > 0 ? `第 ${page + 1} / ${totalPages} 页，本页 ${articles.length} 篇` : '暂无已发布文章'}
        </span>
        <label className="inline-flex items-center gap-[calc(var(--spacing)*6)] text-xs text-ink-tertiary cursor-pointer">
          <span>时间顺序</span>
          <select
            value={sortOrder}
            onChange={event => onSortChange(event.target.value === 'asc' ? 'asc' : 'desc')}
            className="min-h-[calc(var(--spacing)*32)] border border-border-subtle rounded-[calc(var(--spacing)*8)] bg-surface px-[calc(var(--spacing)*10)] text-xs text-ink cursor-pointer"
          >
            <option value="desc">从新到旧</option>
            <option value="asc">从旧到新</option>
          </select>
        </label>
      </div>

      {groups.length === 0 ? (
        <StatePanel title="当前页没有可归档的文章" description="可以返回前一页，或切换时间顺序继续浏览" />
      ) : (
        <div className={`grid gap-[calc(var(--spacing)*16)] transition-opacity duration-200 ${loading ? 'opacity-60 pointer-events-none' : ''}`}>
          {groups.map(group => (
            <details
              key={group.key}
              open
              className="group/details border border-border-subtle rounded-[calc(var(--spacing)*18)] bg-surface overflow-hidden shadow-e1"
            >
              <summary className="flex items-center gap-[calc(var(--spacing)*12)] px-[calc(var(--spacing)*22)] py-[calc(var(--spacing)*18)] cursor-pointer hover:bg-surface-hover/60 transition-colors select-none">
                <span className="size-[calc(var(--spacing)*10)] rounded-full bg-accent ring-4 ring-focus-halo shrink-0" />
                <strong className="text-[calc(var(--spacing)*17)] font-bold text-ink">
                  {group.label}
                </strong>
                <span className="ml-auto">
                  <CountPill>{group.items.length} 篇</CountPill>
                </span>
              </summary>

              <div className="border-t border-border-subtle px-[calc(var(--spacing)*22)] divide-y divide-border-subtle">
                {group.items.map(article => (
                  <article
                    key={article.id}
                    className="group flex flex-col sm:flex-row sm:items-center justify-between gap-[calc(var(--spacing)*12)] py-[calc(var(--spacing)*16)] hover:text-accent transition-colors"
                  >
                    <div className="flex items-center gap-[calc(var(--spacing)*12)] min-w-[calc(var(--spacing)*0)]">
                      <Tag tone={categoryToTagTone(article.category)} size="sm">
                        {article.category}
                      </Tag>
                      <Link
                        to={`/articles/${article.slug}`}
                        className="font-medium text-ink group-hover:text-accent transition-colors truncate text-sm sm:text-base"
                      >
                        {article.title}
                      </Link>
                    </div>
                    <div className="flex items-center gap-[calc(var(--spacing)*12)] text-2xs sm:text-xs text-ink-tertiary shrink-0 tabular-nums">
                      <span>{article.time}</span>
                      <span>·</span>
                      <span>{article.hot} 次阅读</span>
                    </div>
                  </article>
                ))}
              </div>
            </details>
          ))}
        </div>
      )}

      {totalPages > 1 ? (
        <div className="flex flex-col sm:flex-row items-center justify-between gap-[calc(var(--spacing)*16)] pt-[calc(var(--spacing)*32)] mt-[calc(var(--spacing)*32)] border-t border-border-subtle">
          <span className="text-xs text-ink-tertiary tabular-nums">
            第 {page + 1} / {totalPages} 页
          </span>
          <Pagination
            currentPage={page + 1}
            totalPages={totalPages}
            onPageChange={nextPage => onPageChange(nextPage - 1)}
          />
        </div>
      ) : null}
    </div>
  );
};
