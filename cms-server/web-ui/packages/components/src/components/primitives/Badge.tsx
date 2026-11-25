import type { HTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * Badge —— 分类 / 角色 / 计数徽标。
 *
 * 与 StatusPill 的分工（规范 A1.4）：StatusPill 只表达「状态」，用 success / warning /
 * danger / info 语义族；Badge 表达「分类与身份」，用 aux-* 辅助色，两族永不互换。
 * accent 是实心强调，只给「待处理」计数这类需要抢眼的信号。
 */
export const badgeVariants = cva(
  ['inline-flex shrink-0 items-center whitespace-nowrap font-semibold leading-normal'],
  {
    variants: {
      tone: {
        neutral: 'bg-sunken text-ink-secondary',
        accent: 'bg-accent text-on-accent',
        coral: 'bg-accent-subtle text-accent',
        pink: 'bg-aux-pink text-aux-pink-ink',
        apricot: 'bg-aux-apricot text-aux-apricot-ink',
        blue: 'bg-aux-blue text-aux-blue-ink',
        mint: 'bg-aux-mint text-aux-mint-ink',
      },
      shape: {
        pill: 'rounded-pill',
        tag: 'rounded-xs',
      },
      size: {
        sm: 'px-[var(--spacing-6)] py-[var(--spacing-2)] text-2xs',
        md: 'px-[var(--spacing-10)] py-[var(--spacing-2)] text-xs',
      },
    },
    defaultVariants: { tone: 'neutral', shape: 'pill', size: 'md' },
  },
)

export type BadgeTone = NonNullable<VariantProps<typeof badgeVariants>['tone']>
export type BadgeShape = NonNullable<VariantProps<typeof badgeVariants>['shape']>
export type BadgeSize = NonNullable<VariantProps<typeof badgeVariants>['size']>

export interface BadgeProps extends HTMLAttributes<HTMLSpanElement>, VariantProps<typeof badgeVariants> {}

export function Badge({ className, tone = 'neutral', shape = 'pill', size = 'md', ...rest }: BadgeProps) {
  return <span className={cn(badgeVariants({ tone, shape, size }), className)} {...rest} />
}
