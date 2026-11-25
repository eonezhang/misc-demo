import type { HTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * StatusPill —— 状态胶囊（规范 B11）。语义 tone 与 Status 的映射由调用方负责：
 *
 *   published / approved / active → success
 *   pending                       → warning
 *   reviewing                     → info
 *   rejected / spam               → danger
 *   draft / inactive              → neutral
 *
 * 关键决策：状态名是枚举值，因此 nowrap；日文超过 6 字符时缩写成单一名词，
 * 完整语义放 title（B11 的 nowrap + title 策略），不靠换行撑高。
 * 6px 圆点用 before: 伪元素 + currentColor，主题切换零额外代码。
 */
export const statusPillVariants = cva(
  [
    'inline-flex shrink-0 items-center gap-[var(--spacing-6)] whitespace-nowrap rounded-pill',
    'text-xs font-semibold leading-normal',
    'before:size-[var(--spacing-6)] before:shrink-0 before:rounded-circle before:bg-current',
  ],
  {
    variants: {
      tone: {
        neutral: 'bg-sunken text-ink-secondary',
        success: 'bg-success-surface text-success-ink',
        warning: 'bg-warning-surface text-warning-ink',
        danger: 'bg-danger-surface text-danger-ink',
        info: 'bg-info-surface text-info-ink',
      },
      size: {
        sm: 'px-[var(--spacing-10)] py-[var(--spacing-4)] text-xs',
        md: 'px-[var(--spacing-12)] py-[var(--spacing-4)] text-sm',
      },
    },
    defaultVariants: { tone: 'neutral', size: 'sm' },
  },
)

export type PillTone = NonNullable<VariantProps<typeof statusPillVariants>['tone']>
export type PillSize = NonNullable<VariantProps<typeof statusPillVariants>['size']>

/** 9 个状态 → 5 个语义族的唯一映射表。禁止在业务代码里另写一份。 */
export const statusTone: Record<
  | 'published'
  | 'approved'
  | 'active'
  | 'pending'
  | 'reviewing'
  | 'rejected'
  | 'spam'
  | 'draft'
  | 'inactive',
  PillTone
> = {
  published: 'success',
  approved: 'success',
  active: 'success',
  pending: 'warning',
  reviewing: 'info',
  rejected: 'danger',
  spam: 'danger',
  draft: 'neutral',
  inactive: 'neutral',
}

export interface StatusPillProps
  extends HTMLAttributes<HTMLSpanElement>,
    VariantProps<typeof statusPillVariants> {}

export function StatusPill({
  className,
  tone = 'neutral',
  size = 'sm',
  ...rest
}: StatusPillProps) {
  return (
    <span className={cn(statusPillVariants({ tone, size }), className)} {...rest} />
  )
}
