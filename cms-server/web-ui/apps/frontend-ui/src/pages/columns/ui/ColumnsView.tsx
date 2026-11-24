import React from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, CountPill } from '../../../shared/ui';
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
    <div className="w-[min(calc(100%-48px),1200px)] mx-auto py-[46px] pb-[80px]">
      {/* 面包屑导航 */}
      <nav className="flex items-center gap-[10px] text-xs text-ink-tertiary mb-[30px] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">栏目浏览</span>
      </nav>

      {/* 页面标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[24px] pb-[38px] border-b border-border-subtle">
        <div>
          <Eyebrow>Columns</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[42px] font-extrabold text-ink mb-[10px] tracking-tight">
            精选栏目
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            按内容方向划分的长期专题，持续记录值得关注的观点与故事。
          </p>
        </div>
        <CountPill>{columns.length} 个栏目</CountPill>
      </div>

      {/* 栏目网格卡片 */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-[16px] my-[34px]">
        {columns.map(col => (
          <Link
            key={col.code}
            to={`/category?name=${encodeURIComponent(col.name)}`}
            className="group flex items-start gap-[18px] p-[26px] border border-border-subtle rounded-[18px] bg-surface shadow-e1 hover:shadow-e3 hover:-translate-y-[3px] transition-all duration-200"
          >
            <div
              className={cn(
                'size-[48px] rounded-[14px] grid place-items-center font-extrabold text-xl shrink-0 select-none shadow-sm',
                letterStyles[col.tone]
              )}
            >
              {col.letter}
            </div>
            <div className="flex-1 min-w-0">
              <h2 className="text-xl font-bold text-ink mt-[2px] mb-[7px] group-hover:text-accent transition-colors">
                {col.name}
              </h2>
              <p className="text-sm text-ink-secondary mb-[10px] leading-relaxed line-clamp-2">
                {col.description}
              </p>
              <small className="text-xs text-ink-tertiary tabular-nums">
                {col.articleCount} 篇文章持续更新
              </small>
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
};
