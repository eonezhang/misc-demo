import React, { useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, CountPill, Tag, categoryToTagTone, Pagination } from '../../../shared/ui';
import type { ShowcaseArticle } from '../../home/model/mockData';
import { cn } from '../../../lib/cn';

interface CategoryViewProps {
  articles: ShowcaseArticle[];
  initialCategory?: string;
}

const CATEGORIES = ['全部', '城市漫游', '文化现场', '科技观察', '生活方式'];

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
  const [sortOrder, setSortOrder] = useState<'default' | 'hot' | 'date'>('default');
  const [currentPage, setCurrentPage] = useState(1);
  const pageSize = 10;

  const filteredArticles = useMemo(() => {
    let list = [...articles];
    if (activeCategory !== '全部') {
      list = list.filter(a => a.category === activeCategory);
    }
    if (sortOrder === 'hot') {
      list.sort((a, b) => b.hot - a.hot);
    } else if (sortOrder === 'date') {
      list.sort((a, b) => b.id.localeCompare(a.id));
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
    <div className="w-[min(calc(100%-48px),1200px)] mx-auto py-[46px] pb-[80px]">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[10px] text-xs text-ink-tertiary mb-[30px] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">主题分类</span>
      </nav>

      {/* 标题与描述 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[24px] pb-[32px] border-b border-border-subtle">
        <div>
          <Eyebrow>Category</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[42px] font-extrabold text-ink mb-[10px] tracking-tight">
            {activeCategory === '全部' ? '主题分类' : activeCategory}
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            {categoryDescriptions[activeCategory]}
          </p>
        </div>
        <CountPill>{total} 篇文章</CountPill>
      </div>

      {/* 分类可滚动 Tabs */}
      <div className="flex gap-[8px] overflow-x-auto py-[24px] scrollbar-none select-none" role="tablist">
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
                'min-h-[42px] px-[20px] rounded-full text-sm font-semibold border shrink-0 cursor-pointer transition-colors',
                isActive
                  ? 'border-accent bg-accent text-on-accent shadow-accent'
                  : 'border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink'
              )}
            >
              {cat}
            </button>
          );
        })}
      </div>

      {/* 排序工具条 */}
      <div className="flex items-center justify-between gap-4 py-[14px] border-y border-border-subtle text-xs text-ink-tertiary select-none">
        <span>按主题聚合的文章流，帮你更快找到想读的方向</span>
        <label className="inline-flex items-center gap-1.5 cursor-pointer">
          <span>排序</span>
          <select
            value={sortOrder}
            onChange={e => {
              setSortOrder(e.target.value as any);
              setCurrentPage(1);
            }}
            className="min-h-[32px] border border-border-subtle rounded-[8px] bg-surface px-2.5 text-xs text-ink outline-none cursor-pointer"
          >
            <option value="default">最新发布</option>
            <option value="hot">最多阅读</option>
            <option value="date">历史归档</option>
          </select>
        </label>
      </div>

      {/* 文章流列表 */}
      <div className="min-h-[300px]">
        {pagedArticles.length === 0 ? (
          <div className="py-[64px] text-center text-ink-secondary">
            <strong className="block text-lg text-ink font-bold mb-2">该分类暂无文章</strong>
            <p className="text-sm">请查看其他分类</p>
          </div>
        ) : (
          pagedArticles.map(article => (
            <article
              key={article.id}
              className="group grid grid-cols-[130px_1fr] sm:grid-cols-[172px_1fr] gap-[18px] sm:gap-[22px] py-[22px] border-b border-border-subtle hover:bg-surface-hover/50 transition-colors"
            >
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
              <div className="flex flex-col items-start min-w-0">
                <Tag tone={categoryToTagTone(article.category)} size="sm">
                  {article.category}
                </Tag>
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

      {/* 分页 */}
      {total > 0 && (
        <div className="pt-[32px] flex justify-center">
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
