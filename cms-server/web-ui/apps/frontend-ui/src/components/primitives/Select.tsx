import { forwardRef, type SelectHTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * Select —— 原生下拉基元（规范 B2 的同族控件）。尺寸 32 / 36 / 40px，与 Input 对齐。
 *
 * 保留原生 <select> 以继承键盘、读屏与移动端选择器行为；仅用 appearance-none
 * 换掉各系统不一致的箭头，由右侧的内联 chevron 统一。焦点环沿用全局 :focus-visible。
 */
export const selectVariants = cva(
  [
    'block w-full min-w-[calc(var(--spacing)*0)] cursor-pointer appearance-none rounded-md border bg-input text-ink',
    'pr-[var(--spacing-40)]',
    'focus:border-border-focus',
    'disabled:cursor-not-allowed disabled:bg-surface-disabled disabled:text-ink-disabled',
    'transition-colors',
  ],
  {
    variants: {
      size: {
        sm: 'h-[var(--input-height-sm)] pl-[var(--input-padding-x)] text-sm',
        md: 'h-[var(--input-height-md)] pl-[var(--input-padding-x)] text-md',
        lg: 'h-[var(--input-height-lg)] pl-[var(--input-padding-x)] text-lg',
      },
      invalid: { true: 'border-danger', false: 'border-border-input' },
    },
    defaultVariants: { size: 'md', invalid: false },
  },
)

export type SelectSize = NonNullable<VariantProps<typeof selectVariants>['size']>

export interface SelectProps
  extends Omit<SelectHTMLAttributes<HTMLSelectElement>, 'size'>,
    Omit<VariantProps<typeof selectVariants>, 'size'> {
  size?: SelectSize
}

export const Select = forwardRef<HTMLSelectElement, SelectProps>(function Select(
  { className, size = 'md', invalid = false, 'aria-invalid': ariaInvalid, children, ...rest },
  ref,
) {
  return (
    <div className="relative min-w-[calc(var(--spacing)*0)]">
      <select
        ref={ref}
        aria-invalid={ariaInvalid ?? (invalid || undefined)}
        className={cn(selectVariants({ size, invalid }), className)}
        {...rest}
      >
        {children}
      </select>
      <svg
        viewBox="0 0 24 24"
        className="pointer-events-none absolute right-[var(--spacing-12)] top-1/2 size-[var(--icon-size-xs)] -translate-y-1/2 text-ink-tertiary"
        fill="none"
        stroke="currentColor"
        strokeWidth={1.8}
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
      >
        <path d="m6 9 6 6 6-6" />
      </svg>
    </div>
  )
})
