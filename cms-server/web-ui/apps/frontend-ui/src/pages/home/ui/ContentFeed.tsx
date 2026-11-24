import React, { useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, Tag, categoryToTagTone, Pagination } from '../../../shared/ui';
import type { ShowcaseArticle } from '../model/mockData';
import { cn } from '../../../lib/cn';

interface ContentFeedProps {
  articles: ShowcaseArticle[];
  categories?: string[];
}

export const ContentFeed: React.FC<ContentFeedProps> = ({
  articles,
  categories = ['全部', '城市漫游', '文化现场', '科技观察', '生活方式'],
}) => {
  const [viewMode, setViewMode] = useState<'card' | 'text'>('card');
  const [activeFilter, setActiveFilter] = useState('全部');
  const [sortOrder, setSortOrder] = useState<'default' | 'hot' | 'date'>('default');
  const [pageSize, setPageSize] = useState(10);
  const [currentPage, setCurrentPage] = useState(1);

  // 筛选与排序处理
  const filteredAndSortedArticles = useMemo(() => {
    let result = [...articles];

    if (activeFilter !== '全部') {
      result = result.filter(a => a.category === activeFilter);
    }

    if (sortOrder === 'hot') {
      result.sort((a, b) => b.hot - a.hot);
    } else if (sortOrder === 'date') {
      result.sort((a, b) => b.id.localeCompare(a.id));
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
    setSortOrder(e.target.value as any);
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
      {/* 栏头与视图切换 */}
      <div className="flex items-center justify-between gap-4 mb-[20px] pb-[16px] border-b border-border-subtle">
        <div>
          <Eyebrow>Latest articles</Eyebrow>
          <h2 className="text-2xl sm:text-[28px] font-bold text-ink">
            最新内容
          </h2>
        </div>

        {/* 图文 / 文本 视图切换 */}
        <div className="inline-flex p-[3px] border border-border-subtle rounded-[12px] bg-surface select-none">
          <button
            type="button"
            onClick={() => setViewMode('card')}
            className={cn(
              'min-h-[32px] px-[12px] rounded-[8px] text-xs font-semibold cursor-pointer transition-colors',
              viewMode === 'card'
                ? 'bg-ink text-ink-inverse shadow-sm'
                : 'text-ink-secondary hover:text-ink'
            )}
          >
            图文
          </button>
          <button
            type="button"
            onClick={() => setViewMode('text')}
            className={cn(
              'min-h-[32px] px-[12px] rounded-[8px] text-xs font-semibold cursor-pointer transition-colors',
              viewMode === 'text'
                ? 'bg-ink text-ink-inverse shadow-sm'
                : 'text-ink-secondary hover:text-ink'
            )}
          >
            列表
          </button>
        </div>
      </div>

      {/* 筛选与排序工具栏 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-[16px] mb-[18px]">
        {/* 分类快捷筛选 Chips */}
        <div className="flex flex-wrap gap-[8px]" role="toolbar" aria-label="按分类快速筛选">
          {categories.map(cat => {
            const isActive = activeFilter === cat;
            return (
              <button
                key={cat}
                type="button"
                onClick={() => handleFilterClick(cat)}
                className={cn(
                  'min-h-[34px] px-[14px] rounded-full text-xs font-medium border cursor-pointer transition-colors select-none',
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

        {/* 下拉选择 */}
        <div className="flex items-center gap-[12px] self-end sm:self-auto text-xs text-ink-tertiary select-none">
          <label className="inline-flex items-center gap-1.5 whitespace-nowrap">
            <span>排序</span>
            <select
              value={sortOrder}
              onChange={handleSortChange}
              className="min-h-[34px] border border-border-subtle rounded-[8px] bg-surface px-2.5 text-xs text-ink outline-none cursor-pointer"
            >
              <option value="default">最新发布</option>
              <option value="hot">最多阅读</option>
              <option value="date">历史归档</option>
            </select>
          </label>

          <label className="inline-flex items-center gap-1.5 whitespace-nowrap">
            <span>每页</span>
            <select
              value={pageSize}
              onChange={handlePageSizeChange}
              className="min-h-[34px] border border-border-subtle rounded-[8px] bg-surface px-2.5 text-xs text-ink outline-none cursor-pointer"
            >
              <option value="10">10 篇</option>
              <option value="20">20 篇</option>
              <option value="30">30 篇</option>
            </select>
          </label>
        </div>
      </div>

      {/* 文章列表 */}
      <div className="border-t border-border-subtle min-h-[300px]">
        {pagedArticles.length === 0 ? (
          <div className="py-[64px] text-center text-ink-secondary">
            <strong className="block text-lg text-ink font-bold mb-2">没有找到相关内容</strong>
            <p className="text-sm">尝试切换分类或重置筛选条件</p>
          </div>
        ) : (
          pagedArticles.map(article => (
            <article
              key={article.id}
              className={cn(
                'group border-b border-border-subtle transition-colors duration-150 hover:bg-surface-hover/50',
                viewMode === 'card'
                  ? 'grid grid-cols-[130px_1fr] sm:grid-cols-[172px_1fr] gap-[18px] sm:gap-[22px] py-[20px] sm:py-[22px]'
                  : 'flex flex-col gap-1.5 py-[16px]'
              )}
            >
              {viewMode === 'card' && (
                <Link
                  to={`/articles/${article.slug}`}
                  tabIndex={-1}
                  aria-hidden="true"
                  className="w-full aspect-[5/3] sm:w-[172px] sm:h-[112px] overflow-hidden rounded-[12px] border border-thumb-border bg-sunken shrink-0"
                >
                  <img
                    src={article.image}
                    alt=""
                    loading="lazy"
                    decoding="async"
                    className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                  />
                </Link>
              )}

              <div className="flex flex-col items-start min-w-0">
                {viewMode === 'card' && (
                  <Tag tone={categoryToTagTone(article.category)} size="sm">
                    {article.category}
                  </Tag>
                )}
                <h3 className="font-bold text-ink text-base sm:text-lg leading-snug mt-1.5 mb-1.5">
                  <Link
                    to={`/articles/${article.slug}`}
                    className="hover:text-accent transition-colors line-clamp-2"
                  >
                    {article.title}
                  </Link>
                </h3>
                <p className="text-xs sm:text-sm text-ink-secondary line-clamp-2 leading-relaxed mb-2.5">
                  {article.summary}
                </p>
                <div className="mt-auto flex items-center gap-3 text-2xs sm:text-xs text-ink-tertiary tabular-nums">
                  <span>{article.time}</span>
                  <span>·</span>
                  <span>{article.readMinutes} 分钟阅读</span>
                  <span>·</span>
                  <span>{article.hot}℃ 热度</span>
                </div>
              </div>
            </article>
          ))
        )}
      </div>

      {/* 分页控制区 */}
      {totalArticles > 0 && (
        <div className="flex flex-col sm:flex-row items-center justify-between gap-4 pt-[24px]">
          <p className="text-xs text-ink-tertiary tabular-nums">
            显示第 {startIndex}-{endIndex} 篇，共 {totalArticles} 篇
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
