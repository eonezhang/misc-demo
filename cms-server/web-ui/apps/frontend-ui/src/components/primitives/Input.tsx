import { forwardRef, type InputHTMLAttributes, type ReactNode } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * Input —— 文本输入基元（规范 B2）。尺寸 36 / 46 / 48px。
 *
 * 焦点描边转 accent；焦点环由 styles/index.css 的全局 :focus-visible 提供，
 * 组件不重复声明 ring/outline（避免两圈指示器）。invalid 只改描边色（danger），
 * 文案由调用方的 Form Field error 槽承担，不由 input 自己合成。
 */
export const inputVariants = cva(
  [
    'block w-full min-w-[calc(var(--spacing)*0)] rounded-[var(--button-radius)] border bg-input text-ink',
    'placeholder:text-ink-placeholder',
    'focus:border-border-focus',
    'disabled:cursor-not-allowed disabled:bg-surface-disabled disabled:text-ink-disabled',
    'read-only:bg-sunken read-only:text-ink',
    'transition-colors',
  ],
  {
    variants: {
      size: {
        sm: 'h-[var(--input-height-sm)] px-[var(--input-padding-x)] text-sm',
        md: 'h-[var(--input-height-md)] px-[var(--input-padding-x)] text-md',
        lg: 'h-[var(--input-height-lg)] px-[var(--input-padding-x)] text-lg',
      },
      invalid: { true: 'border-danger', false: 'border-border-input' },
      leadingIcon: { true: 'pl-[var(--spacing-40)]', false: '' },
      kbdHint: { true: 'pr-[var(--spacing-12)]', false: '' },
    },
    defaultVariants: {
      size: 'md',
      invalid: false,
      leadingIcon: false,
      kbdHint: false,
    },
  },
)

export type InputSize = NonNullable<VariantProps<typeof inputVariants>['size']>

export interface InputProps
  extends Omit<InputHTMLAttributes<HTMLInputElement>, 'size'>,
    Omit<VariantProps<typeof inputVariants>, 'size' | 'leadingIcon' | 'kbdHint'> {
  size?: InputSize
  /** 前置图标；图标自身带 svg 时必须写 aria-hidden="true" */
  leadingIcon?: ReactNode
  /** 右上角快捷键提示，如 ⌘K */
  kbd?: string
}

export const Input = forwardRef<HTMLInputElement, InputProps>(function Input(
  {
    className,
    size = 'md',
    invalid = false,
    leadingIcon,
    kbd,
    disabled = false,
    readOnly = false,
    'aria-invalid': ariaInvalid,
    ...rest
  },
  ref,
) {
  const hasIcon = Boolean(leadingIcon)
  const hasKbd = typeof kbd === 'string' && kbd.length > 0

  return (
    <div className="relative min-w-[calc(var(--spacing)*0)]">
      {hasIcon ? (
        <span
          className="pointer-events-none absolute left-[var(--spacing-14)] top-1/2 -translate-y-1/2 text-ink-tertiary"
          aria-hidden="true"
        >
          {leadingIcon}
        </span>
      ) : null}

      <input
        ref={ref}
        disabled={disabled}
        readOnly={readOnly}
        aria-invalid={ariaInvalid ?? (invalid || undefined)}
        className={cn(
          inputVariants({
            size,
            invalid,
            leadingIcon: hasIcon,
            kbdHint: hasKbd,
          }),
          className,
        )}
        {...rest}
      />

      {hasKbd ? (
        <kbd
          className="pointer-events-none absolute right-[var(--spacing-10)] top-1/2 -translate-y-1/2 rounded-xs border border-border-subtle bg-sunken px-[var(--spacing-6)] py-[var(--spacing-2)] font-mono text-2xs text-ink-tertiary"
          aria-hidden="true"
        >
          {kbd}
        </kbd>
      ) : null}
    </div>
  )
})
