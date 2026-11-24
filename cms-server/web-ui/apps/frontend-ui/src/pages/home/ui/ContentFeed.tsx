import React, { useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { applyImageFallback, articleFallbackImage } from '../../../entities/article';
import { Eyebrow, Tag, categoryToTagTone, Pagination } from '../../../shared/ui';
import type { ShowcaseArticle } from '../model/mockData';
import { cn } from '../../../lib/cn';

interface ContentFeedProps {
  articles: ShowcaseArticle[];
  categories?: string[];
}

export const ContentFeed: React.FC<ContentFeedProps> = ({
  articles,
  categories = ['全部', '科技观察', '文化现场', '生活方式'],
}) => {
  const [viewMode, setViewMode] = useState<'card' | 'text'>('card');
  const [activeFilter, setActiveFilter] = useState('全部');
  const [sortOrder, setSortOrder] = useState<'default' | 'hot'>('default');
  const [pageSize, setPageSize] = useState(3);
  const [currentPage, setCurrentPage] = useState(1);

  // 筛选与排序处理
  const filteredAndSortedArticles = useMemo(() => {
    let result = [...articles];

    if (activeFilter !== '全部') {
      result = result.filter(a => a.category === activeFilter);
    }

    if (sortOrder === 'hot') {
      result.sort((a, b) => b.hot - a.hot);
    }

    return result;
  }, [articles, activeFilter, sortOrder]);

  const totalArticles = filteredAndSortedArticles.length;
  const totalPages = Math.ceil(totalArticles / pageSize) || 1;

  const pagedArticles = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredAndSortedArticles.slice(start, start + pageSize);
  }, [filteredAndSortedArticles, currentPage, pageSize]);

  const handleFilterClick = (cat: string) => {
    setActiveFilter(cat);
    setCurrentPage(1);
  };

  const handleSortChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setSortOrder(e.target.value === 'hot' ? 'hot' : 'default');
    setCurrentPage(1);
  };

  const handlePageSizeChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setPageSize(Number(e.target.value));
    setCurrentPage(1);
  };

  const startIndex = (currentPage - 1) * pageSize + 1;
  const endIndex = Math.min(currentPage * pageSize, totalArticles);

  return (
    <div className="flex flex-col">
      <div className="flex items-center justify-between gap-[var(--spacing-16)] mb-[var(--spacing-20)] pb-[var(--spacing-16)] border-b border-border-subtle">
        <div>
          <Eyebrow>Fresh reading</Eyebrow>
          <h2 className="text-section font-bold text-ink">最新内容</h2>
        </div>

        <div className="inline-flex p-[calc(var(--spacing)*3)] border border-border-subtle rounded-lg bg-surface select-none" role="group" aria-label="列表展示方式">
          <button
            type="button"
            onClick={() => setViewMode('card')}
            aria-pressed={viewMode === 'card'}
            className={cn(
              'min-h-[calc(var(--spacing)*34)] px-[var(--spacing-14)] rounded-sm text-sm font-semibold cursor-pointer transition-colors',
              viewMode === 'card'
                ? 'bg-ink text-ink-inverse'
                : 'text-ink-secondary hover:text-ink'
            )}
          >
            图文
          </button>
          <button
            type="button"
            onClick={() => setViewMode('text')}
            aria-pressed={viewMode === 'text'}
            className={cn(
              'min-h-[calc(var(--spacing)*34)] px-[var(--spacing-14)] rounded-sm text-sm font-semibold cursor-pointer transition-colors',
              viewMode === 'text'
                ? 'bg-ink text-ink-inverse'
                : 'text-ink-secondary hover:text-ink'
            )}
          >
            纯文字
          </button>
        </div>
      </div>

      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-[var(--spacing-20)] mb-[var(--spacing-14)]">
        <div className="flex flex-wrap gap-[var(--spacing-8)]" role="group" aria-label="内容筛选">
          {categories.map(cat => {
            const isActive = activeFilter === cat;
            return (
              <button
                key={cat}
                type="button"
                onClick={() => handleFilterClick(cat)}
                aria-pressed={isActive}
                className={cn(
                  'min-h-[calc(var(--spacing)*34)] px-[calc(var(--spacing)*13)] rounded-pill text-sm border cursor-pointer transition-colors select-none',
                  isActive
                    ? 'border-accent bg-aux-pink text-aux-pink-ink font-bold'
                    : 'border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink'
                )}
              >
                {cat}
              </button>
            );
          })}
        </div>

        <label className="inline-flex items-center gap-[var(--spacing-8)] self-end sm:self-auto text-sm text-ink-tertiary whitespace-nowrap">
          <span>排序</span>
          <select
            value={sortOrder}
            onChange={handleSortChange}
            className="min-h-[var(--input-height-sm)] border border-border-subtle rounded-sm bg-surface px-[var(--spacing-10)] text-sm text-ink cursor-pointer"
          >
            <option value="default">最新发布</option>
            <option value="hot">热度优先</option>
          </select>
        </label>
      </div>

      <div className="border-t border-border-subtle min-h-[calc(var(--spacing)*200)]">
        {pagedArticles.length === 0 ? (
          <div className="py-[var(--spacing-56)] px-[var(--spacing-24)] text-center text-ink-secondary">
            <strong className="block text-[calc(var(--spacing)*17)] text-ink font-bold mb-[var(--spacing-8)]">没有找到相关内容</strong>
            <p className="text-md">尝试切换分类或重置筛选条件</p>
          </div>
        ) : (
          pagedArticles.map(article => (
            <article
              key={article.id}
              className={cn(
                'group border-b border-border-subtle transition-colors duration-fast hover:bg-surface-hover',
                viewMode === 'card'
                  ? 'grid grid-cols-[calc(var(--spacing)*112)_minmax(0,1fr)] sm:grid-cols-[calc(var(--spacing)*172)_minmax(0,1fr)] gap-[calc(var(--spacing)*13)] sm:gap-[calc(var(--spacing)*22)] py-[calc(var(--spacing)*17)] sm:py-[calc(var(--spacing)*22)]'
                  : 'flex flex-col gap-[calc(var(--spacing)*0)] py-[var(--spacing-18)]'
              )}
            >
              {viewMode === 'card' && (
                <Link
                  to={`/articles/${article.slug}`}
                  tabIndex={-1}
                  aria-hidden="true"
                  className="w-[calc(var(--spacing)*112)] h-[calc(var(--spacing)*86)] sm:w-[calc(var(--spacing)*172)] sm:h-[calc(var(--spacing)*112)] overflow-hidden rounded-[calc(var(--spacing)*13)] border border-thumb-border bg-sunken shrink-0"
                >
                  <img
                    src={article.image}
                    alt=""
                    loading="lazy"
                    decoding="async"
                    onError={event => applyImageFallback(event.currentTarget, articleFallbackImage(article.category))}
                    className="w-full h-full object-cover"
                  />
                </Link>
              )}

              <div className="flex flex-col items-start min-w-[calc(var(--spacing)*0)]">
                {viewMode === 'card' && (
                  <Tag tone={categoryToTagTone(article.category)} size="sm">
                    {article.category}
                  </Tag>
                )}
                <h3 className={cn(
                  'font-bold text-ink leading-[1.45] mt-[var(--spacing-8)] mb-[calc(var(--spacing)*7)]',
                  viewMode === 'card' ? 'text-lg sm:text-[calc(var(--spacing)*19)]' : 'text-lg mt-[calc(var(--spacing)*0)]'
                )}>
                  <Link to={`/articles/${article.slug}`} className="hover:text-accent transition-colors">
                    {article.title}
                  </Link>
                </h3>
                <p className="text-sm text-ink-secondary line-clamp-2 leading-relaxed mb-[var(--spacing-12)]">
                  {article.summary}
                </p>
                <div className="mt-auto flex flex-wrap items-center text-xs sm:text-sm text-ink-tertiary tabular-nums">
                  <span>{article.time} · {article.readMinutes} 分钟阅读 · </span>
                  <Link to="/author/lin" className="underline underline-offset-[calc(var(--spacing)*3)] hover:text-accent">
                    知间编辑部
                  </Link>
                </div>
              </div>
            </article>
          ))
        )}
      </div>

      {totalArticles > 0 && (
        <div className="flex flex-col sm:flex-row items-center justify-between gap-[var(--spacing-14)] pt-[var(--spacing-4)]">
          <label className="inline-flex items-center gap-[var(--spacing-8)] text-sm text-ink-tertiary whitespace-nowrap">
            <span>每页显示</span>
            <select
              value={pageSize}
              onChange={handlePageSizeChange}
              className="min-h-[var(--input-height-sm)] border border-border-subtle rounded-sm bg-surface px-[var(--spacing-10)] text-sm text-ink cursor-pointer"
            >
              <option value="2">2 条</option>
              <option value="3">3 条</option>
              <option value="6">6 条</option>
            </select>
          </label>
          <p className="text-xs text-ink-tertiary tabular-nums m-[calc(var(--spacing)*0)]">
            第 {startIndex}–{endIndex} 条，共 {totalArticles} 条
          </p>
          <Pagination
            currentPage={currentPage}
            totalPages={totalPages}
            onPageChange={page => setCurrentPage(page)}
          />
        </div>
      )}
    </div>
  );
};
