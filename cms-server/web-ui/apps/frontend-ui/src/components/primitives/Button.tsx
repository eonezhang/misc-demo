import { forwardRef, type ButtonHTMLAttributes, type ReactNode } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/cn'

/**
 * Button —— 全站唯一按钮基元（规范 B1）。
 *
 * 尺寸取原型组件规格：sm 38 / md 44 / lg 48 / icon 40（px）。
 * 禁用态只用 opacity（不换色），loading 保留 aria-disabled 与可聚焦性，
 * 与 disabled 的原生属性语义分开处理。
 */
export const buttonVariants = cva(
  [
    'inline-flex shrink-0 items-center justify-center gap-[var(--spacing-8)]',
    'whitespace-normal text-center font-semibold leading-none',
    'rounded-[var(--button-radius)] border border-transparent',
    'cursor-pointer select-none',
    'transition-[background-color,border-color,color,transform,box-shadow] duration-base ease-base',
    'motion-safe:enabled:hover:-translate-y-[calc(var(--spacing)*-1)] enabled:active:translate-y-0 enabled:active:scale-[0.985]',
    'disabled:cursor-not-allowed disabled:opacity-[var(--button-disabled-opacity)]',
    'aria-disabled:cursor-not-allowed',
  ],
  {
    variants: {
      variant: {
        primary: 'bg-accent text-on-accent shadow-accent hover:bg-accent-hover',
        secondary:
          'bg-surface text-ink border-border-subtle hover:border-border-strong hover:bg-raised',
        ghost: 'text-ink-secondary hover:bg-surface-hover hover:text-ink',
        danger: 'bg-danger-solid text-on-danger-solid hover:bg-danger-ink',
        link: 'min-h-[calc(var(--spacing)*0)] min-w-[calc(var(--spacing)*0)] p-[calc(var(--spacing)*0)] text-accent underline-offset-2 hover:underline',
      },
      size: {
        sm: 'min-h-[var(--button-height-sm)] min-w-[calc(var(--spacing)*88)] px-[var(--button-padding-x-sm)] text-sm',
        md: 'min-h-[var(--button-height-md)] min-w-[calc(var(--spacing)*88)] px-[var(--button-padding-x-md)] text-md',
        lg: 'min-h-[var(--button-height-lg)] min-w-[calc(var(--spacing)*88)] px-[var(--button-padding-x-lg)] text-md',
        icon: 'size-[var(--button-size-icon)] min-h-[var(--button-size-icon)] min-w-[calc(var(--spacing)*0)] rounded-circle p-[calc(var(--spacing)*0)]',
      },
    },
    compoundVariants: [
      { variant: 'link', size: ['sm', 'md', 'lg'], class: 'min-h-[calc(var(--spacing)*0)] px-[calc(var(--spacing)*0)] hover:translate-y-0 active:scale-100' },
    ],
    defaultVariants: { variant: 'primary', size: 'md' },
  },
)

export type ButtonVariant = NonNullable<VariantProps<typeof buttonVariants>['variant']>
export type ButtonSize = NonNullable<VariantProps<typeof buttonVariants>['size']>

export interface ButtonProps
  extends ButtonHTMLAttributes<HTMLButtonElement>,
    VariantProps<typeof buttonVariants> {
  /** loading 时显示 spinner，阻止点击，但仍保持可聚焦（aria-disabled） */
  loading?: boolean
  /** 前置图标，调用方传入的 svg 必须自带 aria-hidden="true" */
  icon?: ReactNode
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(function Button(
  {
    className,
    variant = 'primary',
    size = 'md',
    loading = false,
    disabled = false,
    icon,
    children,
    type = 'button',
    onClick,
    ...rest
  },
  ref,
) {
  const busy = loading && !disabled

  return (
    <button
      ref={ref}
      type={type}
      disabled={disabled}
      aria-disabled={busy || undefined}
      aria-busy={loading || undefined}
      data-loading={loading || undefined}
      className={cn(buttonVariants({ variant, size }), className)}
      onClick={(event) => {
        if (loading) {
          event.preventDefault()
          return
        }
        onClick?.(event)
      }}
      {...rest}
    >
      {loading ? (
        <span
          className="size-[var(--icon-size-xs)] shrink-0 animate-spin rounded-circle border-2 border-current border-t-transparent"
          aria-hidden="true"
        />
      ) : icon ? (
        <span className="inline-flex shrink-0" aria-hidden="true">
          {icon}
        </span>
      ) : null}
      {children}
    </button>
  )
})
