import React, { useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { applyImageFallback, articleFallbackImage } from '../../../entities/article';
import { Eyebrow, CountPill, Tag, categoryToTagTone, Pagination } from '../../../shared/ui';
import type { ShowcaseArticle } from '../../home/model/mockData';
import { cn } from '../../../lib/cn';

interface CategoryViewProps {
  articles: ShowcaseArticle[];
  initialCategory?: string;
}

const CATEGORIES = ['全部', '生活方式', '文化现场', '城市漫游', '科技观察'];
const categoryTabLabels: Record<string, string> = {
  '全部': '全部',
  '生活方式': '慢生活',
  '文化现场': '阅读',
  '城市漫游': '城市',
  '科技观察': '数字生活',
};

const categoryDescriptions: Record<string, string> = {
  '全部': '聚合全站各领域优质长文，按发布时间持续收录。',
  '城市漫游': '在熟悉的街道发现新细节，重新测量我们与附近的关系。',
  '文化现场': '书籍、展览与读书会，记录文化在具体空间里的生长与流动。',
  '科技观察': '关注工具对注意力的重构，在智能浪潮里保持自主思考的节奏。',
  '生活方式': '为生活留出空白，探索不被日程填满的日常可能。',
};

export const CategoryView: React.FC<CategoryViewProps> = ({
  articles,
  initialCategory = '全部',
}) => {
  const [activeCategory, setActiveCategory] = useState(
    CATEGORIES.includes(initialCategory) ? initialCategory : '全部'
  );
  const [viewMode, setViewMode] = useState<'card' | 'text'>('card');
  const [sortOrder, setSortOrder] = useState<'default' | 'hot'>('default');
  const [pageSize, setPageSize] = useState(3);
  const [currentPage, setCurrentPage] = useState(1);

  const filteredArticles = useMemo(() => {
    let list = [...articles];
    if (activeCategory !== '全部') {
      list = list.filter(a => a.category === activeCategory);
    }
    if (sortOrder === 'hot') {
      list.sort((a, b) => b.hot - a.hot);
    }
    return list;
  }, [articles, activeCategory, sortOrder]);

  const total = filteredArticles.length;
  const totalPages = Math.ceil(total / pageSize) || 1;
  const pagedArticles = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredArticles.slice(start, start + pageSize);
  }, [filteredArticles, currentPage, pageSize]);

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">主题分类</span>
      </nav>

      {/* 标题与描述 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*32)] border-b border-border-subtle">
        <div>
          <Eyebrow>Category</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            {activeCategory === '全部' ? '主题分类' : activeCategory}
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            {categoryDescriptions[activeCategory]}
          </p>
        </div>
        <CountPill>{total} 篇文章</CountPill>
      </div>

      {/* 分类可滚动 Tabs */}
      <div className="flex gap-[calc(var(--spacing)*8)] overflow-x-auto py-[calc(var(--spacing)*24)] scrollbar-none select-none" role="tablist">
        {CATEGORIES.map(cat => {
          const isActive = activeCategory === cat;
          return (
            <button
              key={cat}
              type="button"
              role="tab"
              aria-selected={isActive}
              onClick={() => {
                setActiveCategory(cat);
                setCurrentPage(1);
              }}
              className={cn(
                'min-h-[calc(var(--spacing)*42)] px-[calc(var(--spacing)*20)] rounded-full text-sm font-semibold border shrink-0 cursor-pointer transition-colors',
                isActive
                  ? 'border-accent bg-accent text-on-accent shadow-accent'
                  : 'border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink'
              )}
            >
              {categoryTabLabels[cat]}
            </button>
          );
        })}
      </div>

      <div className="flex items-center justify-between gap-[var(--spacing-16)] mb-[var(--spacing-20)]">
        <div>
          <Eyebrow>Articles in this topic</Eyebrow>
          <h2 className="text-section font-bold text-ink">分类文章</h2>
        </div>
        <div className="inline-flex p-[calc(var(--spacing)*3)] border border-border-subtle rounded-lg bg-surface" role="group" aria-label="列表展示方式">
          <button
            type="button"
            aria-pressed={viewMode === 'card'}
            onClick={() => setViewMode('card')}
            className={cn(
              'min-h-[calc(var(--spacing)*34)] px-[var(--spacing-14)] rounded-sm text-sm font-semibold transition-colors',
              viewMode === 'card' ? 'bg-ink text-ink-inverse' : 'text-ink-secondary hover:text-ink'
            )}
          >
            图文
          </button>
          <button
            type="button"
            aria-pressed={viewMode === 'text'}
            onClick={() => setViewMode('text')}
            className={cn(
              'min-h-[calc(var(--spacing)*34)] px-[var(--spacing-14)] rounded-sm text-sm font-semibold transition-colors',
              viewMode === 'text' ? 'bg-ink text-ink-inverse' : 'text-ink-secondary hover:text-ink'
            )}
          >
            纯文字
          </button>
        </div>
      </div>

      {/* 排序工具条 */}
      <div className="flex items-center justify-between gap-[calc(var(--spacing)*16)] py-[calc(var(--spacing)*14)] border-y border-border-subtle text-xs text-ink-tertiary select-none">
        <span>{activeCategory === '全部' ? '展示全部分类文章' : `已筛选：${activeCategory}`}</span>
        <label className="inline-flex items-center gap-[calc(var(--spacing)*6)] cursor-pointer">
          <span>排序</span>
          <select
            value={sortOrder}
            onChange={e => {
              setSortOrder(e.target.value === 'hot' ? 'hot' : 'default');
              setCurrentPage(1);
            }}
            className="min-h-[var(--input-height-sm)] border border-border-subtle rounded-[calc(var(--spacing)*8)] bg-surface px-[calc(var(--spacing)*10)] text-xs text-ink cursor-pointer"
          >
            <option value="default">最新发布</option>
            <option value="hot">热度优先</option>
          </select>
        </label>
      </div>

      {/* 文章流列表 */}
      <div className="min-h-[calc(var(--spacing)*300)]">
        {pagedArticles.length === 0 ? (
          <div className="py-[calc(var(--spacing)*64)] text-center text-ink-secondary">
            <strong className="block text-lg text-ink font-bold mb-[calc(var(--spacing)*8)]">该分类暂无文章</strong>
            <p className="text-sm">请查看其他分类</p>
          </div>
        ) : (
          pagedArticles.map(article => (
            <article
              key={article.id}
              className={cn(
                'group border-b border-border-subtle hover:bg-surface-hover transition-colors',
                viewMode === 'card'
                  ? 'grid grid-cols-[calc(var(--spacing)*112)_minmax(0,1fr)] sm:grid-cols-[calc(var(--spacing)*172)_minmax(0,1fr)] gap-[calc(var(--spacing)*13)] sm:gap-[calc(var(--spacing)*22)] py-[calc(var(--spacing)*17)] sm:py-[calc(var(--spacing)*22)]'
                  : 'flex flex-col gap-0 py-[var(--spacing-18)]'
              )}
            >
              {viewMode === 'card' && <Link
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
              </Link>}
              <div className="flex flex-col items-start min-w-[calc(var(--spacing)*0)]">
                {viewMode === 'card' && <Tag tone={categoryToTagTone(article.category)} size="sm">
                  {article.category}
                </Tag>}
                <h3 className={cn('font-bold text-ink leading-[1.45] mb-[calc(var(--spacing)*7)]', viewMode === 'card' ? 'text-lg sm:text-[calc(var(--spacing)*19)] mt-[var(--spacing-8)]' : 'text-lg mt-0')}>
                  <Link
                    to={`/articles/${article.slug}`}
                    className="hover:text-accent transition-colors"
                  >
                    {article.title}
                  </Link>
                </h3>
                <p className="text-xs sm:text-sm text-ink-secondary line-clamp-2 leading-relaxed mb-[calc(var(--spacing)*10)]">
                  {article.summary}
                </p>
                <div className="mt-auto flex flex-wrap items-center text-xs sm:text-sm text-ink-tertiary tabular-nums">
                  <span>{article.time} · {article.readMinutes} 分钟阅读 · </span>
                  <Link to="/author/lin" className="underline underline-offset-[calc(var(--spacing)*3)] hover:text-accent">知间编辑部</Link>
                </div>
              </div>
            </article>
          ))
        )}
      </div>

      {/* 分页 */}
      {total > 0 && (
        <div className="flex flex-col sm:flex-row items-center justify-between gap-[var(--spacing-14)] pt-[var(--spacing-4)]">
          <label className="inline-flex items-center gap-[var(--spacing-8)] text-sm text-ink-tertiary whitespace-nowrap">
            <span>每页显示</span>
            <select
              value={pageSize}
              onChange={event => {
                setPageSize(Number(event.target.value));
                setCurrentPage(1);
              }}
              className="min-h-[var(--input-height-sm)] border border-border-subtle rounded-sm bg-surface px-[var(--spacing-10)] text-sm text-ink cursor-pointer"
            >
              <option value="2">2 条</option>
              <option value="3">3 条</option>
              <option value="6">6 条</option>
            </select>
          </label>
          <p className="m-0 text-xs text-ink-tertiary tabular-nums">
            第 {(currentPage - 1) * pageSize + 1}–{Math.min(currentPage * pageSize, total)} 条，共 {total} 条
          </p>
          <Pagination
            currentPage={currentPage}
            totalPages={totalPages}
            onPageChange={p => setCurrentPage(p)}
          />
        </div>
      )}
    </div>
  );
};
