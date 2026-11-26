type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger';

const base =
  'inline-flex items-center justify-center gap-[var(--spacing-8)] min-h-[var(--button-height-md)] px-[var(--button-padding-x-md)] rounded-[var(--button-radius)] text-md font-semibold transition-[background-color,border-color,color,transform,box-shadow] duration-base ease-base enabled:hover:-translate-y-[calc(var(--spacing)*-1)] enabled:active:translate-y-0 enabled:active:scale-[0.985] disabled:opacity-[var(--button-disabled-opacity)] disabled:cursor-not-allowed cursor-pointer select-none';

const variants: Record<ButtonVariant, string> = {
  primary: 'bg-accent text-on-accent shadow-accent hover:bg-accent-hover',
  secondary: 'border border-border-subtle bg-surface text-ink hover:border-border-strong hover:bg-raised',
  ghost: 'text-ink-secondary hover:bg-surface-hover hover:text-ink',
  danger: 'bg-danger-solid text-on-danger-solid hover:bg-danger-ink',
};

/** 按钮与按钮样式链接共用的 class，保证圆角、高度、字重一致 */
export function buttonClass(variant: ButtonVariant = 'primary'): string {
  return `${base} ${variants[variant]}`;
}

