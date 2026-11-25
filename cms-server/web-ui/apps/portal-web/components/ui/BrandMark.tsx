import React from 'react';
import { cn } from '../../lib/cn';

interface BrandMarkProps {
  className?: string;
  size?: 'sm' | 'md' | 'lg';
}

const sizeClasses = {
  sm: 'size-[calc(var(--spacing)*24)] rounded-[calc(var(--spacing)*7)]',
  md: 'size-[calc(var(--spacing)*30)] rounded-[calc(var(--spacing)*9)]',
  lg: 'size-[calc(var(--spacing)*36)] rounded-[calc(var(--spacing)*11)]',
};

/**
 * 品牌专属三杠印章（知间 Mark）
 * 珊瑚朱红底色，-4deg 微倾斜，三根粗细不同的横杠
 */
export const BrandMark: React.FC<BrandMarkProps> = ({ className, size = 'md' }) => {
  return (
    <span
      className={cn(
        'relative grid place-items-center bg-accent -rotate-4 shrink-0 transition-transform duration-200 group-hover:rotate-0 select-none',
        sizeClasses[size],
        className
      )}
      aria-hidden="true"
    >
      <i className="absolute w-[44%] h-[calc(var(--spacing)*3)] rounded-full bg-bg-mark-bar -translate-y-[calc(var(--spacing)*5)]" />
      <i className="absolute w-[54%] h-[calc(var(--spacing)*3)] rounded-full bg-bg-mark-bar" />
      <i className="absolute w-[34%] h-[calc(var(--spacing)*3)] rounded-full bg-bg-mark-bar translate-y-[calc(var(--spacing)*5)]" />
    </span>
  );
};
