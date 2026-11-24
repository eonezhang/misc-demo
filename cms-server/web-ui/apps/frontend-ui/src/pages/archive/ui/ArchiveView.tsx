import React, { useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, CountPill, Tag, categoryToTagTone } from '../../../shared/ui';
import type { ShowcaseArticle } from '../../home/model/mockData';
import { cn } from '../../../lib/cn';

interface ArchiveViewProps {
  articles: ShowcaseArticle[];
}

interface MonthGroup {
  key: string;
  year: string;
  month: string;
  label: string;
  items: ShowcaseArticle[];
}

export const ArchiveView: React.FC<ArchiveViewProps> = ({ articles }) => {
  const [selectedYear, setSelectedYear] = useState<string>('all');
  const [sortOrder, setSortOrder] = useState<'desc' | 'asc'>('desc');

  // 按年份和月份组织文章
  const groups = useMemo(() => {
    // 模拟编年归档分组（2026年11月、2026年10月、2025年12月等）
    const monthMap: Record<string, ShowcaseArticle[]> = {
      '2026-11': articles.slice(0, 5),
      '2026-10': articles.slice(5, 8),
      '2025-12': articles.slice(8, 11),
    };

    let result: MonthGroup[] = [
      { key: '2026-11', year: '2026', month: '11', label: '2026 年 11 月', items: monthMap['2026-11'] },
      { key: '2026-10', year: '2026', month: '10', label: '2026 年 10 月', items: monthMap['2026-10'] },
      { key: '2025-12', year: '2025', month: '12', label: '2025 年 12 月', items: monthMap['2025-12'] },
    ];

    if (selectedYear !== 'all') {
      result = result.filter(g => g.year === selectedYear);
    }

    if (sortOrder === 'asc') {
      result.reverse();
    }

    return result;
  }, [articles, selectedYear, sortOrder]);

  const totalArticles = useMemo(() => {
    return groups.reduce((acc, cur) => acc + cur.items.length, 0);
  }, [groups]);

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">文章归档</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>Archive</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            文章归档
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            按发布时间梳理的历史文章，记录知间陪伴阅读的每一个月。
          </p>
        </div>
        <CountPill>{totalArticles} 篇文章</CountPill>
      </div>

      {/* 年份筛选与排序工具条 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-[calc(var(--spacing)*16)] my-[calc(var(--spacing)*28)]">
        <div className="flex flex-wrap gap-[calc(var(--spacing)*8)]">
          {[
            { id: 'all', label: '全部年份' },
            { id: '2026', label: '2026 年' },
            { id: '2025', label: '2025 年' },
          ].map(year => {
            const isActive = selectedYear === year.id;
            return (
              <button
                key={year.id}
                type="button"
                onClick={() => setSelectedYear(year.id)}
                className={cn(
                  'min-h-[calc(var(--spacing)*34)] px-[calc(var(--spacing)*16)] rounded-full text-xs font-semibold border cursor-pointer transition-colors select-none',
                  isActive
                    ? 'border-accent bg-accent text-on-accent shadow-accent'
                    : 'border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink'
                )}
              >
                {year.label}
              </button>
            );
          })}
        </div>

        <label className="inline-flex items-center gap-[calc(var(--spacing)*6)] text-xs text-ink-tertiary self-end sm:self-auto cursor-pointer">
          <span>时间顺序</span>
          <select
            value={sortOrder}
            onChange={e => setSortOrder(e.target.value as any)}
            className="min-h-[calc(var(--spacing)*32)] border border-border-subtle rounded-[calc(var(--spacing)*8)] bg-surface px-[calc(var(--spacing)*10)] text-xs text-ink cursor-pointer"
          >
            <option value="desc">从新到旧</option>
            <option value="asc">从旧到新</option>
          </select>
        </label>
      </div>

      {/* 时光轴折叠月份群组 */}
      <div className="grid gap-[calc(var(--spacing)*16)]">
        {groups.map(group => (
          <details
            key={group.key}
            open
            className="group/details border border-border-subtle rounded-[calc(var(--spacing)*18)] bg-surface overflow-hidden shadow-e1"
          >
            <summary className="flex items-center gap-[calc(var(--spacing)*12)] px-[calc(var(--spacing)*22)] py-[calc(var(--spacing)*18)] cursor-pointer hover:bg-surface-hover/60 transition-colors select-none">
              {/* 圆点指示器 */}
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
                    <span>{article.readMinutes} 分钟</span>
                  </div>
                </article>
              ))}
            </div>
          </details>
        ))}
      </div>
    </div>
  );
};
