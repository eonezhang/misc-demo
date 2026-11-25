import { forwardRef, type HTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * Card —— 卡片基元（规范 B14）。三种基元合并为一个组件 + 属性：
 * elevated（默认，e3）/ flat（e1）/ interactive（e1 + hover 位移）。
 *
 * 关键决策：interactive 的 hover 只做 translateY(-2px)，不改阴影。
 * 规范明确禁止「一屏多卡同时改阴影」——那会让整页闪动，
 * 与「精密而安静」直接冲突。
 */
export const cardVariants = cva(
  [
    'grid min-w-[calc(var(--spacing)*0)] gap-[var(--spacing-12)] rounded-xl border border-border-subtle bg-surface',
    'transition-transform',
  ],
  {
    variants: {
      variant: {
        elevated: 'shadow-e3',
        flat: 'shadow-e1',
        interactive: 'shadow-e1 hover:-translate-y-[var(--spacing-2)]',
      },
      padding: {
        none: 'p-[calc(var(--spacing)*0)]',
        sm: 'p-[var(--spacing-16)]',
        md: 'p-[var(--spacing-20)]',
        lg: 'p-[var(--spacing-24)]',
      },
    },
    defaultVariants: { variant: 'elevated', padding: 'sm' },
  },
)

export type CardVariant = NonNullable<VariantProps<typeof cardVariants>['variant']>
export type CardPadding = NonNullable<VariantProps<typeof cardVariants>['padding']>

export interface CardProps
  extends HTMLAttributes<HTMLDivElement>,
    VariantProps<typeof cardVariants> {}

export const Card = forwardRef<HTMLDivElement, CardProps>(function Card(
  { className, variant = 'elevated', padding = 'sm', ...rest },
  ref,
) {
  return (
    <div
      ref={ref}
      className={cn(cardVariants({ variant, padding }), className)}
      {...rest}
    />
  )
})
