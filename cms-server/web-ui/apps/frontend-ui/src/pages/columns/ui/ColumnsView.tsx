import React from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow } from '../../../shared/ui';
import type { ColumnData } from '../../../entities/content/model/contentData';
import { cn } from '../../../lib/cn';

interface ColumnsViewProps {
  columns: ColumnData[];
}

const letterStyles: Record<ColumnData['tone'], string> = {
  amber: 'bg-aux-apricot text-aux-apricot-ink',
  coral: 'bg-aux-pink text-aux-pink-ink',
  blue: 'bg-aux-blue text-aux-blue-ink',
  green: 'bg-aux-mint text-aux-mint-ink',
};

export const ColumnsView: React.FC<ColumnsViewProps> = ({ columns }) => {
  return (
    <div className="shell page-shell">
      {/* 面包屑导航 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">栏目浏览</span>
      </nav>

      {/* 页面标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*38)] border-b border-border-subtle">
        <div>
          <Eyebrow>Explore columns</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            按栏目浏览
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            从稳定的内容栏目进入，找到你习惯阅读的主题。
          </p>
        </div>
        <Link to="/" className="min-h-[var(--button-height-sm)] px-[var(--button-padding-x-sm)] inline-flex items-center justify-center rounded-[var(--button-radius)] border border-border-subtle bg-surface text-sm font-semibold text-ink hover:border-border-strong hover:bg-raised transition-colors">
          返回首页
        </Link>
      </div>

      {/* 栏目网格卡片 */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-[calc(var(--spacing)*16)] my-[calc(var(--spacing)*34)]">
        {columns.map(col => (
          <Link
            key={col.code}
            to={`/category?name=${encodeURIComponent(col.name)}`}
            className="group flex items-start gap-[calc(var(--spacing)*18)] p-[calc(var(--spacing)*26)] border border-border-subtle rounded-[calc(var(--spacing)*18)] bg-surface shadow-e1 hover:-translate-y-[calc(var(--spacing)*3)] transition-[transform,border-color] duration-base"
          >
            <div
              className={cn(
                'size-[calc(var(--spacing)*48)] rounded-[calc(var(--spacing)*14)] grid place-items-center font-extrabold text-xl shrink-0 select-none shadow-sm',
                letterStyles[col.tone]
              )}
            >
              {col.letter}
            </div>
            <div className="flex-1 min-w-[calc(var(--spacing)*0)]">
              <h2 className="text-xl font-bold text-ink mt-[calc(var(--spacing)*2)] mb-[calc(var(--spacing)*7)] group-hover:text-accent transition-colors">
                {col.name}
              </h2>
              <p className="text-sm text-ink-secondary mb-[calc(var(--spacing)*10)] leading-relaxed line-clamp-2">
                {col.description}
              </p>
              <small className="text-xs text-ink-tertiary tabular-nums">
                {col.articleCount} 篇文章
              </small>
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
};
