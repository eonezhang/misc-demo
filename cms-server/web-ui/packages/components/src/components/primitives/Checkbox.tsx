import { forwardRef, type InputHTMLAttributes, type ReactNode } from 'react'
import { cn } from '../../lib/cn'

/**
 * Checkbox —— 复选框基元。
 *
 * 用原生 input[type=checkbox]（键盘、读屏、表单提交零成本），勾选色走 accent-color，
 * 随主题令牌自动切换。传 label 时整行可点击；不传 label 时调用方必须提供 aria-label。
 */
export interface CheckboxProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'type' | 'size'> {
  /** 行内标签；与 description 一起放进同一个 <label>，扩大点击区域 */
  label?: ReactNode
  /** 标签下方的次要说明 */
  description?: ReactNode
}

const boxClass =
  'size-[var(--icon-size-xs)] shrink-0 cursor-pointer accent-accent disabled:cursor-not-allowed disabled:opacity-[var(--button-disabled-opacity)]'

export const Checkbox = forwardRef<HTMLInputElement, CheckboxProps>(function Checkbox(
  { className, label, description, disabled, ...rest },
  ref,
) {
  if (label === undefined) {
    return <input ref={ref} type="checkbox" disabled={disabled} className={cn(boxClass, className)} {...rest} />
  }

  return (
    <label
      className={cn(
        'inline-flex min-w-[calc(var(--spacing)*0)] items-start gap-[var(--spacing-10)] text-sm text-ink-secondary',
        disabled ? 'cursor-not-allowed opacity-[var(--button-disabled-opacity)]' : 'cursor-pointer',
      )}
    >
      <input
        ref={ref}
        type="checkbox"
        disabled={disabled}
        className={cn(boxClass, 'mt-[var(--spacing-2)]', className)}
        {...rest}
      />
      <span className="grid min-w-[calc(var(--spacing)*0)] gap-[var(--spacing-2)]">
        <span>{label}</span>
        {description ? <span className="text-xs text-ink-tertiary">{description}</span> : null}
      </span>
    </label>
  )
})
