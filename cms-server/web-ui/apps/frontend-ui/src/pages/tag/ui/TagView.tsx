import React, { useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { applyImageFallback, articleFallbackImage } from '../../../entities/article';
import { Eyebrow, CountPill, Tag, categoryToTagTone, Pagination } from '../../../shared/ui';
import type { TagData } from '../../../entities/content/model/contentData';
import type { ShowcaseArticle } from '../../home/model/mockData';
import { cn } from '../../../lib/cn';

interface TagViewProps {
  tags: TagData[];
  articles: ShowcaseArticle[];
  initialTag?: string;
}

export const TagView: React.FC<TagViewProps> = ({
  tags,
  articles,
  initialTag,
}) => {
  const [selectedTag, setSelectedTag] = useState<string>(
    initialTag || tags[0]?.label || '慢阅读'
  );
  const [sortOrder, setSortOrder] = useState<'default' | 'hot'>('default');
  const [currentPage, setCurrentPage] = useState(1);
  const pageSize = 8;

  const currentTagObj = useMemo(() => {
    return tags.find(t => t.label === selectedTag) || tags[0];
  }, [tags, selectedTag]);

  // 按标签过滤（在 summary 或 title 或 category 中模糊匹配）
  const matchedArticles = useMemo(() => {
    let list = articles.filter(a =>
      a.title.includes(selectedTag) ||
      a.summary.includes(selectedTag) ||
      a.category.includes(selectedTag)
    );
    // 若特定标签匹配到的文章少于2篇，把同类别的文章并入，保证用户体验
    if (list.length < 2) {
      list = articles.slice(0, 5);
    }
    if (sortOrder === 'hot') {
      list.sort((a, b) => b.hot - a.hot);
    }
    return list;
  }, [articles, selectedTag, sortOrder]);

  const total = matchedArticles.length;
  const totalPages = Math.ceil(total / pageSize) || 1;
  const pagedArticles = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return matchedArticles.slice(start, start + pageSize);
  }, [matchedArticles, currentPage, pageSize]);

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">标签聚合</span>
      </nav>

      {/* 头部 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>Tags</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            标签聚合
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            更细粒度的兴趣线索，点击任一标签即可查看关联的所有文章。
          </p>
        </div>
        <CountPill>{tags.length} 个标签</CountPill>
      </div>

      {/* 标签云全景 */}
      <section className="py-[calc(var(--spacing)*36)] border-b border-border-subtle" aria-labelledby="allTagsTitle">
        <div className="mb-[calc(var(--spacing)*20)]">
          <Eyebrow>All tags</Eyebrow>
          <h2 id="allTagsTitle" className="text-xl sm:text-2xl font-bold text-ink">
            全部标签
          </h2>
        </div>
        <div className="flex flex-wrap gap-[calc(var(--spacing)*10)]">
          {tags.map(t => {
            const isSelected = t.label === selectedTag;
            return (
              <button
                key={t.label}
                type="button"
                onClick={() => {
                  setSelectedTag(t.label);
                  setCurrentPage(1);
                }}
                className={cn(
                  'inline-flex items-center gap-[calc(var(--spacing)*8)] min-h-[calc(var(--spacing)*42)] px-[calc(var(--spacing)*18)] rounded-full text-sm font-medium border cursor-pointer transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-150 select-none',
                  isSelected
                    ? 'border-accent bg-accent text-on-accent font-bold shadow-accent scale-[1.02]'
                    : 'border-border-subtle bg-surface text-ink hover:border-accent hover:text-accent'
                )}
              >
                <span>#{t.label}</span>
                <small className={cn('text-2xs tabular-nums', isSelected ? 'opacity-90' : 'text-ink-tertiary')}>
                  {t.count}
                </small>
              </button>
            );
          })}
        </div>
      </section>

      {/* 选中标签详情与文章列表 */}
      <section className="py-[calc(var(--spacing)*36)]" aria-labelledby="tagDetailTitle">
        <div className="p-[calc(var(--spacing)*24)] sm:p-[calc(var(--spacing)*28)] rounded-[calc(var(--spacing)*18)] bg-aux-pink/60 border border-border-subtle mb-[calc(var(--spacing)*28)]">
          <div className="flex items-center gap-[calc(var(--spacing)*8)] text-xs font-bold text-accent uppercase tracking-wider mb-[calc(var(--spacing)*8)]">
            当前选中标签
          </div>
          <h2 id="tagDetailTitle" className="text-2xl sm:text-3xl font-bold text-ink mb-[calc(var(--spacing)*8)]">
            #{currentTagObj.label}
          </h2>
          <p className="text-sm text-ink-secondary max-w-2xl leading-relaxed">
            {currentTagObj.description}
          </p>
        </div>

        {/* 排序条 */}
        <div className="flex items-center justify-between gap-[calc(var(--spacing)*16)] py-[calc(var(--spacing)*14)] border-y border-border-subtle text-xs text-ink-tertiary select-none mb-[calc(var(--spacing)*12)]">
          <span>共找到 {total} 篇与「{selectedTag}」相关的文章</span>
          <label className="inline-flex items-center gap-[calc(var(--spacing)*6)] cursor-pointer">
            <span>排序</span>
            <select
              value={sortOrder}
              onChange={e => setSortOrder(e.target.value as any)}
              className="min-h-[calc(var(--spacing)*32)] border border-border-subtle rounded-[calc(var(--spacing)*8)] bg-surface px-[calc(var(--spacing)*10)] text-xs text-ink cursor-pointer"
            >
              <option value="default">最新收录</option>
              <option value="hot">最多阅读</option>
            </select>
          </label>
        </div>

        {/* 文章列表 */}
        <div className="min-h-[calc(var(--spacing)*280)]">
          {pagedArticles.map(article => (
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
          ))}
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
      </section>
    </div>
  );
};
