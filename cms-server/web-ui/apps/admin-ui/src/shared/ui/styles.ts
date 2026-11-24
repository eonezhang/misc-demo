// 兼容层：尚未迁移到 src/components/primitives 的页面继续使用这些配方。
// 新页面禁止继续扩张 ui.*；新增控件应直接使用 Button / Input / Card。

const control =
  'inline-flex shrink-0 items-center justify-center gap-[var(--spacing-8)] min-h-[var(--button-height-md)] px-[var(--button-padding-x-md)] rounded-md border border-transparent text-md font-semibold ' +
  'transition-[background-color,border-color,color,transform] duration-150 ease-out hover:-translate-y-px active:translate-y-0 active:scale-[0.985] ' +
  'disabled:opacity-[var(--button-disabled-opacity)] disabled:pointer-events-none cursor-pointer';

export const ui = {
  /** 主操作：每屏最多一个 */
  btnPrimary: `${control} bg-accent text-on-accent shadow-accent hover:bg-accent-hover`,
  /** 次要操作 */
  btnSecondary: `${control} bg-surface text-ink border-border-subtle hover:border-border-strong hover:bg-input`,
  /** 文字按钮 / 工具栏按钮 */
  btnGhost: `${control} text-ink-secondary hover:bg-surface-hover hover:text-ink`,
  /** 破坏性操作 */
  btnDanger: `${control} bg-danger-solid text-on-danger-solid hover:bg-danger-ink`,
  /** 破坏性次要操作 */
  btnDangerGhost: `${control} text-danger hover:bg-danger-soft`,
  /** 小号控件（行内操作），32px 高 */
  sm: 'h-[var(--button-height-sm)]! px-[var(--button-padding-x-sm)]! text-meta!',
  /** 仅图标按钮，36px 见方 */
  icon: 'w-[var(--button-height-md)]! px-0!',
  /** 小号仅图标按钮，32px 见方；不要与 sm 叠用（两者的 px 都是 important，会互相冲突） */
  iconSm: 'h-[var(--button-height-sm)]! w-[var(--button-height-sm)]! px-0!',

  input:
    'h-[var(--input-height-md)] w-full rounded-md border border-border-input bg-input px-[var(--input-padding-x)] text-md text-ink placeholder:text-ink-placeholder ' +
    'transition-[border-color] duration-150 focus:border-border-focus disabled:bg-surface-disabled disabled:text-ink-disabled',
  textarea:
    'w-full rounded-md border border-border-input bg-input px-[var(--input-padding-x)] py-[var(--spacing-8)] text-md text-ink leading-relaxed placeholder:text-ink-placeholder ' +
    'transition-[border-color] duration-150 focus:border-border-focus',
  label: 'block text-sm font-semibold text-ink-secondary mb-[var(--spacing-6)]',
  hint: 'text-xs text-ink-tertiary',

  card: 'bg-surface rounded-xl border border-border-subtle shadow-e3',
  cardHeader: 'flex items-center justify-between gap-[var(--spacing-16)] px-[var(--spacing-24)] py-[var(--spacing-16)] border-b border-border-subtle',
  cardTitle: 'font-sans text-lg font-semibold text-ink',

  /** 表格：轻量表头，数据行使用原型 hover 面。 */
  th: 'px-[var(--spacing-14)] h-[var(--button-height-lg)] text-left text-xs font-semibold text-ink-tertiary border-b border-border-subtle whitespace-nowrap',
  td: 'px-[var(--spacing-14)] py-[var(--spacing-14)] text-sm text-ink-secondary border-b border-border-subtle align-middle',
  tr: 'transition-colors duration-150 hover:bg-surface-hover',

  /** 中性角标：计数、角色、编码等 */
  tag: 'inline-flex items-center h-[var(--spacing-24)] px-[var(--spacing-8)] rounded-md bg-raised text-xs text-fg-2 whitespace-nowrap',
  mono: 'font-mono text-meta text-fg-3 tabular-nums',

  /** 空状态与加载 */
  empty: 'py-[var(--spacing-64)] text-center text-sm text-fg-3',

  /** 弹窗 */
  overlay: 'fixed inset-0 z-scrim grid place-items-center bg-overlay-soft p-[var(--spacing-20)]',
  dialog: 'w-full max-w-lg rounded-xl bg-surface border border-border-subtle shadow-e4',

  /** 提示条 */
  noticeDanger: 'flex items-start gap-[var(--spacing-8)] rounded-lg bg-danger-soft px-[var(--spacing-12)] py-[var(--spacing-10)] text-meta text-danger',
  noticeWarning: 'flex items-start gap-[var(--spacing-8)] rounded-lg bg-warning-soft px-[var(--spacing-12)] py-[var(--spacing-10)] text-meta text-warning',
  noticeInfo: 'flex items-start gap-[var(--spacing-8)] rounded-lg bg-raised px-[var(--spacing-12)] py-[var(--spacing-10)] text-meta text-fg-2',
} as const;
