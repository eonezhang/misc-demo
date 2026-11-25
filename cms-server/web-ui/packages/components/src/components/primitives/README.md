# Primitives API 速查

组件只消费 `@theme` 令牌生成的 utility 类。变体全部由 cva 管理；`cn()` 是唯一的 className 合并入口。
组件规则权威见仓库根目录 `DESIGN.md`（UI 任务按需加载；入口约定见 `AGENTS.md`）。

---

## Button

```tsx
<Button variant="secondary" size="md" icon={<SearchIcon />} onClick={...}>搜索</Button>
<Button loading>处理中…</Button>
```

| Prop | 类型 | 默认 | 说明 |
|---|---|---|---|
| `variant` | `'primary' \| 'secondary' \| 'ghost' \| 'danger' \| 'link'` | `'primary'` | 视觉语义，见下表 |
| `size` | `'sm' \| 'md' \| 'lg' \| 'icon'` | `'md'` | 38 / 44 / 48 / 40px |
| `loading` | `boolean` | `false` | spinner + 阻止点击 + `aria-busy` + `aria-disabled`，仍可聚焦 |
| `icon` | `ReactNode` | — | 前置图标；调用方给图标写 `aria-hidden="true"` |
| 其余 | `ButtonHTMLAttributes<HTMLButtonElement>` | — | 含 `disabled`、`type`、`aria-label` 等 |

| variant | 视觉语义 | 主要令牌类 |
|---|---|---|
| primary | 每屏最多 1 个主操作 | `bg-accent text-on-accent shadow-accent hover:bg-accent-hover` |
| secondary | 次要操作、取消 | `bg-surface text-ink border-border-subtle` |
| ghost | 工具条、行内动作 | `text-ink-secondary hover:bg-surface-hover` |
| danger | 删除、清空 | `bg-danger-solid text-on-danger-solid` |
| link | 内联跳转 | `text-accent hover:underline`，无底无描边 |

| size | 高度 | 横向内距 | 字号 |
|---|---|---|---|
| sm | 38px (`min-h-[var(--button-height-sm)]`) | 14px (`px-[var(--button-padding-x-sm)]`) | 13px (`text-sm`) |
| md | 44px (`min-h-[var(--button-height-md)]`) | 18px (`px-[var(--button-padding-x-md)]`) | 14px (`text-md`) |
| lg | 48px (`min-h-[var(--button-height-lg)]`) | 20px (`px-[var(--button-padding-x-lg)]`) | 14px (`text-md`) |
| icon | 40×40 (`size-[var(--button-size-icon)]`) | 0 | — |

状态：hover 由各 variant 定义；focus-visible 由全局 `:focus-visible` 基线统一提供（3px `--color-focus-ring` 环 + 3px 偏移），组件不重复声明；active 使用 1px 位移与 `scale(0.985)`；disabled = 原生 `disabled` + `opacity-[var(--button-disabled-opacity)]`（0.48）+ `cursor-not-allowed`（不换色，规范 B1）；loading 见上表。

---

## Input

```tsx
<Input size="md" leadingIcon={<SearchIcon />} kbd="⌘K" placeholder="搜索内容" />
<Input invalid aria-describedby="err" />
```

| Prop | 类型 | 默认 | 说明 |
|---|---|---|---|
| `size` | `'sm' \| 'md' \| 'lg'` | `'md'` | 36 / 46 / 48px |
| `invalid` | `boolean` | `false` | 描边转 danger；错误文案由调用方渲染 |
| `leadingIcon` | `ReactNode` | — | 前置图标，自动让出 `pl-10` |
| `kbd` | `string` | — | 右上角快捷键提示，自动让出 `pr-12` |
| 其余 | `InputHTMLAttributes<HTMLInputElement>`（已 `Omit<'size'>`） | — | `disabled` / `readOnly` / `aria-invalid` 等 |

| 状态 | 表现 |
|---|---|
| default | `bg-input border-border-input text-ink` |
| focus | `border-border-focus` 描边 + 全局 `:focus-visible` 焦点环；光晕 `--color-focus-halo` 仅装饰，不作指示器 |
| invalid | `border-danger` + `aria-invalid` |
| disabled | `bg-surface-disabled text-ink-disabled`，原生 `disabled` |
| readonly | `bg-sunken text-ink`（内容仍可读可复制） |

---

## Card

```tsx
<Card variant="interactive" padding="lg">…</Card>
```

| Prop | 类型 | 默认 | 说明 |
|---|---|---|---|
| `variant` | `'elevated' \| 'flat' \| 'interactive'` | `'elevated'` | 见下表 |
| `padding` | `'none' \| 'sm' \| 'md' \| 'lg'` | `'sm'` | 0 / 16 / 20 / 24px；默认 sm=16px 对齐 `--card-padding` 基准 |
| 其余 | `HTMLAttributes<HTMLDivElement>` | — | 原生 div 属性 |

| variant | 视觉语义 |
|---|---|
| elevated | 默认卡片，`shadow-e3` |
| flat | 内嵌面板，`shadow-e1` |
| interactive | `shadow-e1` + hover `translateY(-2px)`；**刻意不改阴影**，避免一屏多卡闪动 |

---

## StatusPill

```tsx
<StatusPill tone={statusTone[status]} size="sm" title={status}>已发布</StatusPill>
```

| Prop | 类型 | 默认 | 说明 |
|---|---|---|---|
| `tone` | `'neutral' \| 'success' \| 'warning' \| 'danger' \| 'info'` | `'neutral'` | 语义族，不是分类色 |
| `size` | `'sm' \| 'md'` | `'sm'` | 12 / 14px |
| 其余 | `HTMLAttributes<HTMLSpanElement>` | — | `title` 用于长日文补全 |

- 形状：`rounded-pill` + `before:` 6px 圆点（`currentColor`），主题切换零额外代码。
- `statusTone` 导出唯一的状态映射表（9 状态 → 5 语义族），禁止在业务代码复制。
- 状态名是枚举值，`nowrap`；日文超过 6 字符缩写 + `title`，不换行撑高。
