import { forwardRef, type TextareaHTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * Textarea —— 多行输入基元。与 Input 共用边框、底色与状态语义。
 *
 * 只允许纵向拉伸（resize-y），避免横向撑破栅格；高度由调用方的 rows 决定。
 * invalid 只改描边色，错误文案由表单字段容器渲染。
 */
export const textareaVariants = cva(
  [
    'block w-full min-w-[calc(var(--spacing)*0)] resize-y rounded-md border bg-input text-ink',
    'px-[var(--input-padding-x)] py-[var(--spacing-8)] text-md leading-normal',
    'placeholder:text-ink-placeholder',
    'focus:border-border-focus',
    'disabled:cursor-not-allowed disabled:bg-surface-disabled disabled:text-ink-disabled',
    'read-only:bg-sunken read-only:text-ink',
    'transition-colors',
  ],
  {
    variants: {
      invalid: { true: 'border-danger', false: 'border-border-input' },
    },
    defaultVariants: { invalid: false },
  },
)

export interface TextareaProps
  extends TextareaHTMLAttributes<HTMLTextAreaElement>,
    VariantProps<typeof textareaVariants> {}

export const Textarea = forwardRef<HTMLTextAreaElement, TextareaProps>(function Textarea(
  { className, invalid = false, rows = 3, 'aria-invalid': ariaInvalid, ...rest },
  ref,
) {
  return (
    <textarea
      ref={ref}
      rows={rows}
      aria-invalid={ariaInvalid ?? (invalid || undefined)}
      className={cn(textareaVariants({ invalid }), className)}
      {...rest}
    />
  )
})
