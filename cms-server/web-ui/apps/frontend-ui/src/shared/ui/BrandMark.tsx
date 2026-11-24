import React from 'react';
import { cn } from '../../lib/cn';

interface BrandMarkProps {
  className?: string;
  size?: 'sm' | 'md' | 'lg';
}

const sizeClasses = {
  sm: 'size-[24px] rounded-[7px]',
  md: 'size-[30px] rounded-[9px]',
  lg: 'size-[36px] rounded-[11px]',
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
      <i className="absolute w-[44%] h-[3px] rounded-full bg-bg-mark-bar -translate-y-[5px]" />
      <i className="absolute w-[54%] h-[3px] rounded-full bg-bg-mark-bar" />
      <i className="absolute w-[34%] h-[3px] rounded-full bg-bg-mark-bar translate-y-[5px]" />
    </span>
  );
};
