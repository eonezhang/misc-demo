import { forwardRef, type ButtonHTMLAttributes } from 'react'
import { cva } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * Switch —— 开关基元（role="switch"），38×22px 胶囊。
 *
 * 开关表达「立即生效的二元状态」（启用 / 停用、授予 / 收回），不是表单提交型复选。
 * 选中色用 success 语义族（状态含义），滑块在两个主题下都与轨道保持对比。
 * 视觉状态全部由 aria-checked 驱动，组件不持有内部状态（受控）。
 */
export const switchVariants = cva([
  'group relative inline-flex h-[calc(var(--spacing)*22)] w-[calc(var(--spacing)*38)] shrink-0 cursor-pointer',
  'items-center rounded-pill border border-transparent bg-border-strong p-[calc(var(--spacing)*0)] transition-colors',
  'aria-checked:bg-success-solid',
  'disabled:cursor-not-allowed disabled:opacity-[var(--button-disabled-opacity)]',
])

const thumbClass = [
  'pointer-events-none absolute left-[var(--spacing-2)] top-[var(--spacing-2)] size-[var(--spacing-16)]',
  'rounded-circle bg-raised shadow-e1 transition-transform',
  'group-aria-checked:translate-x-[var(--spacing-16)] group-aria-checked:bg-on-success-solid',
].join(' ')

export interface SwitchProps
  extends Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'role' | 'onChange' | 'children'> {
  checked: boolean
  onCheckedChange?: (checked: boolean) => void
}

export const Switch = forwardRef<HTMLButtonElement, SwitchProps>(function Switch(
  { className, checked, onCheckedChange, onClick, type = 'button', ...rest },
  ref,
) {
  return (
    <button
      ref={ref}
      type={type}
      role="switch"
      aria-checked={checked}
      className={cn(switchVariants(), className)}
      onClick={(event) => {
        onClick?.(event)
        if (!event.defaultPrevented) onCheckedChange?.(!checked)
      }}
      {...rest}
    >
      <span className={thumbClass} aria-hidden="true" />
    </button>
  )
})
