import React from 'react';
import { cva, type VariantProps } from 'class-variance-authority';
import { cn } from '../../lib/cn';

export const tagVariants = cva(
  'inline-flex items-center justify-center font-bold whitespace-nowrap rounded-[calc(var(--spacing)*6)] select-none transition-colors duration-150',
  {
    variants: {
      tone: {
        coral: 'bg-aux-pink text-aux-pink-ink',
        blue: 'bg-aux-blue text-aux-blue-ink',
        green: 'bg-aux-mint text-aux-mint-ink',
        amber: 'bg-aux-apricot text-aux-apricot-ink',
        neutral: 'bg-sunken text-ink-secondary',
      },
      size: {
        sm: 'text-xs px-[calc(var(--spacing)*9)] py-[var(--spacing-4)]',
        md: 'text-xs px-[calc(var(--spacing)*9)] py-[var(--spacing-4)]',
        lg: 'text-sm px-[var(--spacing-12)] py-[var(--spacing-6)]',
      },
    },
    defaultVariants: {
      tone: 'coral',
      size: 'md',
    },
  }
);

export type TagTone = NonNullable<VariantProps<typeof tagVariants>['tone']>;

export interface TagProps
  extends React.HTMLAttributes<HTMLSpanElement>,
    VariantProps<typeof tagVariants> {
  children: React.ReactNode;
}

export function categoryToTagTone(category: string): TagTone {
  if (/漫游|旅行|城市/i.test(category)) return 'coral';
  if (/文化|现场|历史/i.test(category)) return 'amber';
  if (/科技|观察|商业/i.test(category)) return 'blue';
  if (/生活|灵感|健康/i.test(category)) return 'green';
  return 'coral';
}

export const Tag: React.FC<TagProps> = ({ className, tone, size, children, ...props }) => {
  return (
    <span className={cn(tagVariants({ tone, size }), className)} {...props}>
      {children}
    </span>
  );
};
