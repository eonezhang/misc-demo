import React, { useState, useMemo, useEffect } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Search } from 'lucide-react';
import { applyImageFallback, articleFallbackImage } from '../../../entities/article';
import { Eyebrow, CountPill, Tag, categoryToTagTone, Pagination } from '../../../shared/ui';
import type { ShowcaseArticle } from '../../home/model/mockData';
import { cn } from '../../../lib/cn';

interface SearchViewProps {
  articles: ShowcaseArticle[];
}

export const SearchView: React.FC<SearchViewProps> = ({ articles }) => {
  const [searchParams, setSearchParams] = useSearchParams();
  const queryParam = searchParams.get('q') || '';
  const [keyword, setKeyword] = useState(queryParam);
  const [activeCategory, setActiveCategory] = useState<string>('all');
  const [sortOrder, setSortOrder] = useState<'default' | 'hot'>('default');
  const [currentPage, setCurrentPage] = useState(1);
  const pageSize = 8;

  useEffect(() => {
    setKeyword(queryParam);
    setCurrentPage(1);
  }, [queryParam]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setSearchParams(keyword.trim() ? { q: keyword.trim() } : {});
    setCurrentPage(1);
  };

  const results = useMemo(() => {
    const q = queryParam.trim().toLowerCase();
    let list = articles;

    if (q) {
      list = list.filter(
        a =>
          a.title.toLowerCase().includes(q) ||
          a.summary.toLowerCase().includes(q) ||
          a.category.toLowerCase().includes(q)
      );
    }

    if (activeCategory !== 'all') {
      list = list.filter(a => a.category === activeCategory);
    }

    if (sortOrder === 'hot') {
      list.sort((a, b) => b.hot - a.hot);
    }

    return list;
  }, [articles, queryParam, activeCategory, sortOrder]);

  const total = results.length;
  const totalPages = Math.ceil(total / pageSize) || 1;
  const pagedResults = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return results.slice(start, start + pageSize);
  }, [results, currentPage, pageSize]);

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">内容搜索</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>Search</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            内容搜索
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            在全站文章、栏目与标签中快速查找你感兴趣的主题。
          </p>
        </div>
        <CountPill>{total} 篇匹配</CountPill>
      </div>

      {/* 内联搜索表单 */}
      <form
        onSubmit={handleSearchSubmit}
        role="search"
        className="flex items-center gap-[calc(var(--spacing)*12)] max-w-2xl my-[calc(var(--spacing)*28)]"
      >
        <div className="relative flex-1">
          <Search className="absolute left-[calc(var(--spacing)*16)] top-1/2 -translate-y-1/2 size-[calc(var(--spacing)*18)] text-ink-tertiary" aria-hidden="true" />
          <input
            type="search"
            value={keyword}
            onChange={e => setKeyword(e.target.value)}
            placeholder="搜索文章、栏目或关键词..."
            className="w-full h-[calc(var(--spacing)*48)] pl-[calc(var(--spacing)*44)] pr-[calc(var(--spacing)*16)] rounded-[calc(var(--spacing)*11)] border border-border-input bg-input text-ink text-sm placeholder:text-ink-placeholder"
          />
        </div>
        <button
          type="submit"
          className="min-h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*24)] rounded-[calc(var(--spacing)*11)] bg-accent text-on-accent text-sm font-semibold shadow-accent hover:bg-accent-hover cursor-pointer transition-colors shrink-0"
        >
          搜索
        </button>
      </form>

      {/* 过滤与排序条 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-[calc(var(--spacing)*16)] py-[calc(var(--spacing)*14)] border-y border-border-subtle text-xs text-ink-tertiary select-none mb-[calc(var(--spacing)*12)]">
        <div className="flex flex-wrap gap-[calc(var(--spacing)*8)]">
          {['all', '城市漫游', '文化现场', '科技观察', '生活方式'].map(cat => {
            const isActive = activeCategory === cat;
            return (
              <button
                key={cat}
                type="button"
                onClick={() => {
                  setActiveCategory(cat);
                  setCurrentPage(1);
                }}
                className={cn(
                  'min-h-[calc(var(--spacing)*30)] px-[calc(var(--spacing)*12)] rounded-full text-xs font-medium border cursor-pointer transition-colors',
                  isActive
                    ? 'border-accent bg-aux-pink text-aux-pink-ink font-bold'
                    : 'border-border-subtle bg-surface text-ink-secondary hover:text-ink'
                )}
              >
                {cat === 'all' ? '全部分类' : cat}
              </button>
            );
          })}
        </div>

        <label className="inline-flex items-center gap-[calc(var(--spacing)*6)] self-end sm:self-auto cursor-pointer">
          <span>排序</span>
          <select
            value={sortOrder}
            onChange={e => setSortOrder(e.target.value as any)}
            className="min-h-[calc(var(--spacing)*32)] border border-border-subtle rounded-[calc(var(--spacing)*8)] bg-surface px-[calc(var(--spacing)*10)] text-xs text-ink cursor-pointer"
          >
            <option value="default">相关度优先</option>
            <option value="hot">最多阅读</option>
          </select>
        </label>
      </div>

      {/* 搜索结果列表 */}
      <div className="min-h-[calc(var(--spacing)*300)]">
        {pagedResults.length === 0 ? (
          <div className="py-[calc(var(--spacing)*64)] text-center text-ink-secondary">
            <strong className="block text-lg text-ink font-bold mb-[calc(var(--spacing)*8)]">未找到与「{queryParam}」相关的结果</strong>
            <p className="text-sm">建议尝试缩短关键词，或按分类浏览文章</p>
          </div>
        ) : (
          pagedResults.map(article => (
            <article
              key={article.id}
              className="group grid grid-cols-[calc(var(--spacing)*130)_1fr] sm:grid-cols-[calc(var(--spacing)*172)_1fr] gap-[calc(var(--spacing)*18)] sm:gap-[calc(var(--spacing)*22)] py-[calc(var(--spacing)*22)] border-b border-border-subtle hover:bg-surface-hover/50 transition-colors"
            >
              <Link
                to={`/articles/${article.slug}`}
                tabIndex={-1}
                aria-hidden="true"
                className="w-full aspect-[5/3] sm:w-[calc(var(--spacing)*172)] sm:h-[calc(var(--spacing)*112)] overflow-hidden rounded-[calc(var(--spacing)*12)] border border-thumb-border bg-sunken shrink-0"
              >
                <img
                  src={article.image}
                  alt=""
                  loading="lazy"
                  decoding="async"
                  onError={event => applyImageFallback(event.currentTarget, articleFallbackImage(article.category))}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                />
              </Link>
              <div className="flex flex-col items-start min-w-[calc(var(--spacing)*0)]">
                <Tag tone={categoryToTagTone(article.category)} size="sm">
                  {article.category}
                </Tag>
                <h3 className="font-bold text-ink text-base sm:text-lg leading-snug mt-[calc(var(--spacing)*6)] mb-[calc(var(--spacing)*6)]">
                  <Link
                    to={`/articles/${article.slug}`}
                    className="hover:text-accent transition-colors line-clamp-2"
                  >
                    {article.title}
                  </Link>
                </h3>
                <p className="text-xs sm:text-sm text-ink-secondary line-clamp-2 leading-relaxed mb-[calc(var(--spacing)*10)]">
                  {article.summary}
                </p>
                <div className="mt-auto flex items-center gap-[calc(var(--spacing)*12)] text-2xs sm:text-xs text-ink-tertiary tabular-nums">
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

      {/* 分页 */}
      {total > pageSize && (
        <div className="pt-[calc(var(--spacing)*32)] flex justify-center">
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
