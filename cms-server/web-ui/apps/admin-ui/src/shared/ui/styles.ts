// 后台统一的样式配方：按钮、输入框、卡片等只从这里取，保证尺寸、圆角、颜色一致。
// 尺寸：控件 36px 高 / 圆角 8；卡片圆角 12；弹窗圆角 16；角标圆角 6。

const control =
  'inline-flex items-center justify-center gap-[var(--spacing-8)] h-[var(--button-height-md)] px-[var(--spacing-16)] rounded-lg text-sm font-medium ' +
  'transition-[background-color,border-color,color,transform] duration-150 ease-out active:scale-[0.98] ' +
  'disabled:opacity-50 disabled:pointer-events-none cursor-pointer';

export const ui = {
  /** 主操作：每屏最多一个 */
  btnPrimary: `${control} bg-forest text-white hover:bg-forest-deep`,
  /** 次要操作 */
  btnSecondary: `${control} bg-surface text-fg border border-line-strong hover:bg-raised`,
  /** 文字按钮 / 工具栏按钮 */
  btnGhost: `${control} text-fg-2 hover:bg-raised hover:text-fg`,
  /** 破坏性操作 */
  btnDanger: `${control} bg-danger text-white hover:bg-danger/90`,
  /** 破坏性次要操作 */
  btnDangerGhost: `${control} text-danger hover:bg-danger-soft`,
  /** 小号控件（行内操作），32px 高 */
  sm: 'h-[var(--button-height-sm)]! px-[var(--button-padding-x-sm)]! text-meta!',
  /** 仅图标按钮，36px 见方 */
  icon: 'w-[var(--button-height-md)]! px-0!',
  /** 小号仅图标按钮，32px 见方；不要与 sm 叠用（两者的 px 都是 important，会互相冲突） */
  iconSm: 'h-[var(--button-height-sm)]! w-[var(--button-height-sm)]! px-0!',

  input:
    'h-[var(--input-height-md)] w-full rounded-lg border border-line-strong bg-surface px-[var(--input-padding-x)] text-sm text-fg placeholder:text-fg-3 ' +
    'outline-none transition-[border-color] duration-150 focus:border-forest disabled:bg-raised disabled:text-fg-3',
  textarea:
    'w-full rounded-lg border border-line-strong bg-surface px-[var(--input-padding-x)] py-[var(--spacing-8)] text-sm text-fg leading-relaxed placeholder:text-fg-3 ' +
    'outline-none transition-[border-color] duration-150 focus:border-forest',
  label: 'block text-meta font-medium text-fg-2 mb-[var(--spacing-6)]',
  hint: 'text-meta text-fg-3',

  card: 'bg-surface rounded-xl border border-line',
  cardHeader: 'flex items-center justify-between gap-[var(--spacing-16)] px-[var(--spacing-20)] py-[var(--spacing-16)] border-b border-line',
  cardTitle: 'font-serif text-base font-semibold text-fg',

  /** 表格：表头为低一级表面 + 次要文字，行 hover 提一级 */
  th: 'px-[var(--spacing-16)] h-[var(--button-height-lg)] text-left text-meta font-medium text-fg-3 bg-raised border-b border-line whitespace-nowrap',
  td: 'px-[var(--spacing-16)] py-[var(--spacing-12)] text-sm text-fg-2 border-b border-line align-middle',
  tr: 'transition-colors duration-150 hover:bg-raised/60',

  /** 中性角标：计数、角色、编码等 */
  tag: 'inline-flex items-center h-[var(--spacing-24)] px-[var(--spacing-8)] rounded-md bg-raised text-xs text-fg-2 whitespace-nowrap',
  mono: 'font-mono text-meta text-fg-3 tabular-nums',

  /** 空状态与加载 */
  empty: 'py-[var(--spacing-64)] text-center text-sm text-fg-3',

  /** 弹窗 */
  overlay: 'fixed inset-0 z-50 grid place-items-center bg-fg/30 p-[var(--spacing-16)]',
  dialog: 'w-full max-w-lg rounded-2xl bg-surface border border-line shadow-e3',

  /** 提示条 */
  noticeDanger: 'flex items-start gap-[var(--spacing-8)] rounded-lg bg-danger-soft px-[var(--spacing-12)] py-[var(--spacing-10)] text-meta text-danger',
  noticeWarning: 'flex items-start gap-[var(--spacing-8)] rounded-lg bg-warning-soft px-[var(--spacing-12)] py-[var(--spacing-10)] text-meta text-warning',
  noticeInfo: 'flex items-start gap-[var(--spacing-8)] rounded-lg bg-raised px-[var(--spacing-12)] py-[var(--spacing-10)] text-meta text-fg-2',
} as const;
