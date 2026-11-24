import React from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { cn } from '../../lib/cn';

interface PaginationProps {
  currentPage: number;
  totalPages: number;
  onPageChange: (page: number) => void;
  className?: string;
}

export function getPageNumbers(current: number, total: number): (number | 'ellipsis')[] {
  if (total <= 7) {
    return Array.from({ length: total }, (_, i) => i + 1);
  }

  const pages: (number | 'ellipsis')[] = [1];
  const start = Math.max(2, current - 1);
  const end = Math.min(total - 1, current + 1);

  if (start > 2) pages.push('ellipsis');
  for (let i = start; i <= end; i++) {
    pages.push(i);
  }
  if (end < total - 1) pages.push('ellipsis');
  pages.push(total);

  return pages;
}

export const Pagination: React.FC<PaginationProps> = ({
  currentPage,
  totalPages,
  onPageChange,
  className,
}) => {
  if (totalPages <= 1) return null;

  const pageNumbers = getPageNumbers(currentPage, totalPages);

  return (
    <nav className={cn('flex items-center justify-center gap-[var(--spacing-8)] select-none', className)} aria-label="分页导航">
      <button
        type="button"
        disabled={currentPage <= 1}
        onClick={() => onPageChange(currentPage - 1)}
        className="size-[calc(var(--spacing)*38)] grid place-items-center rounded-[calc(var(--spacing)*10)] border border-border-subtle bg-surface text-ink-secondary hover:border-accent hover:text-accent disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
        aria-label="上一页"
      >
        <ChevronLeft className="size-[calc(var(--spacing)*16)]" strokeWidth={2} aria-hidden="true" />
      </button>

      {pageNumbers.map((page, index) => {
        if (page === 'ellipsis') {
          return (
            <span
              key={`ellipsis-${index}`}
              className="size-[calc(var(--spacing)*38)] grid place-items-center text-ink-tertiary text-sm"
              aria-hidden="true"
            >
              …
            </span>
          );
        }

        const isCurrent = page === currentPage;

        return (
          <button
            key={page}
            type="button"
            aria-current={isCurrent ? 'page' : undefined}
            onClick={() => onPageChange(page)}
            className={cn(
              'size-[calc(var(--spacing)*38)] grid place-items-center rounded-[calc(var(--spacing)*10)] text-sm font-medium border transition-colors',
              isCurrent
                ? 'border-accent bg-accent text-on-accent font-bold shadow-accent'
                : 'border-border-subtle bg-surface text-ink hover:border-border-strong hover:bg-raised'
            )}
          >
            {page}
          </button>
        );
      })}

      <button
        type="button"
        disabled={currentPage >= totalPages}
        onClick={() => onPageChange(currentPage + 1)}
        className="size-[calc(var(--spacing)*38)] grid place-items-center rounded-[calc(var(--spacing)*10)] border border-border-subtle bg-surface text-ink-secondary hover:border-accent hover:text-accent disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
        aria-label="下一页"
      >
        <ChevronRight className="size-[calc(var(--spacing)*16)]" strokeWidth={2} aria-hidden="true" />
      </button>
    </nav>
  );
};
