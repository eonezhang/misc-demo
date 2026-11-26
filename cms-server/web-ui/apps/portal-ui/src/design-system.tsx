import { useState, type ReactNode } from 'react'
import { Badge, Button, Card, Checkbox, Input, Select, StatusPill, Switch, Textarea, statusTone } from '@/components'
import { useThemePreference, type ThemePreference } from '@/features/toggle-theme'

type Theme = ThemePreference

// 产品契约 zhijian-theme 的三态：由 features/toggle-theme 统一持久化与解析，画廊只负责循环切换。
const themeOrder: Theme[] = ['light', 'dark', 'system']
const themeLabel: Record<Theme, string> = {
  light: '浅色',
  dark: '深色',
  system: '跟随系统',
}

function nextThemeOf(current: Theme): Theme {
  return themeOrder[(themeOrder.indexOf(current) + 1) % themeOrder.length]
}

function SunIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      className="size-[var(--icon-size-xs)]"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      aria-hidden="true"
    >
      <circle cx="12" cy="12" r="4" />
      <path d="M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2" />
    </svg>
  )
}

function MoonIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      className="size-[var(--icon-size-xs)]"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      aria-hidden="true"
    >
      <path d="M20 14.5A8.2 8.2 0 0 1 9.5 4 8.5 8.5 0 1 0 20 14.5Z" />
    </svg>
  )
}

function SystemIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      className="size-[var(--icon-size-xs)]"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      aria-hidden="true"
    >
      <rect x="3" y="4" width="18" height="13" rx="2" />
      <path d="M8 21h8M12 17v4" />
    </svg>
  )
}

function SearchIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      className="size-[var(--icon-size-xs)]"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      aria-hidden="true"
    >
      <circle cx="11" cy="11" r="6" />
      <path d="m20 20-4-4" />
    </svg>
  )
}

function Section({
  id,
  title,
  note,
  children,
}: {
  id: string
  title: string
  note: string
  children: ReactNode
}) {
  return (
    <section id={id} className="border-t border-border-subtle py-[var(--spacing-8)] first:border-t-0">
      <h2 className="text-xl font-semibold tracking-snug text-ink">{title}</h2>
      <p className="mt-[var(--spacing-4)] max-w-2xl text-sm text-ink-secondary">{note}</p>
      <div className="mt-[var(--spacing-20)] grid gap-[var(--spacing-16)]">{children}</div>
    </section>
  )
}

function Swatch({ label, className }: { label: string; className: string }) {
  return (
    <div className="flex items-center gap-[var(--spacing-12)] rounded-md border border-border-subtle bg-surface p-[var(--spacing-12)]">
      <span className={`size-[var(--icon-size-md)] shrink-0 rounded-sm ${className}`} aria-hidden="true" />
      <code className="text-xs text-ink-secondary">{label}</code>
    </div>
  )
}

export default function App() {
  const { preference: theme, setPreference } = useThemePreference()
  const [switchOn, setSwitchOn] = useState(true)
  const [subscribed, setSubscribed] = useState(false)

  const toggleTheme = () => setPreference(nextThemeOf(theme))
  const themeIcon =
    theme === 'dark' ? <MoonIcon /> : theme === 'light' ? <SunIcon /> : <SystemIcon />

  const statuses = [
    'published',
    'draft',
    'reviewing',
    'rejected',
    'pending',
    'approved',
    'spam',
    'active',
    'inactive',
  ] as const

  return (
    <div className="min-h-dvh bg-page text-ink">
      <header className="sticky top-[calc(var(--spacing)*0)] z-[var(--z-header)] border-b border-border-subtle bg-bg-header">
        <div className="mx-auto flex max-w-shell items-center justify-between gap-[var(--spacing-16)] px-[var(--spacing-24)] py-[var(--spacing-4)]">
          <div>
            <p className="text-lg font-semibold tracking-tight">知间 · Atlas UI</p>
            <p className="text-xs text-ink-tertiary">Tailwind v4 / React 19 / TypeScript</p>
          </div>
          <Button
            variant="secondary"
            size="icon"
            onClick={toggleTheme}
            aria-label={`当前${themeLabel[theme]}，点击切换到${themeLabel[nextThemeOf(theme)]}`}
          >
            {themeIcon}
          </Button>
        </div>
      </header>

      <main className="mx-auto max-w-shell px-[var(--spacing-24)] pb-[var(--spacing-64)]">
        <div className="py-[var(--spacing-10)]">
          <h1 className="text-3xl font-semibold tracking-tight">组件画廊</h1>
          <p className="mt-[var(--spacing-8)] max-w-2xl text-md leading-relaxed text-ink-secondary">
            本页不是产品页面，而是组件层可用性证明：每个原型的全部变体与状态都在此渲染，
            所有样式来自 <code className="font-mono text-sm">@theme</code> 令牌，没有硬编码色值。
          </p>
        </div>

        <Section
          id="buttons"
          title="Button"
          note="5 个变体 × 4 个尺寸；三语文案可横向生长，关键操作不截断。"
        >
          <div className="flex flex-wrap items-center gap-[var(--spacing-12)]">
            <Button>开始免费试用</Button>
            <Button variant="secondary">保存草稿</Button>
            <Button variant="ghost">预览</Button>
            <Button variant="danger">删除文章</Button>
            <Button variant="link">查看全部</Button>
          </div>
          <div className="flex flex-wrap items-center gap-[var(--spacing-12)]">
            <Button size="sm">small 32px</Button>
            <Button size="md">medium 36px</Button>
            <Button size="lg">large 40px</Button>
            <Button size="icon" aria-label="搜索">
              <SearchIcon />
            </Button>
          </div>
          <div className="flex flex-wrap items-center gap-[var(--spacing-12)]">
            <Button disabled>已禁用</Button>
            <Button loading>处理中…</Button>
            <Button variant="secondary" icon={<SearchIcon />}>
              搜索
            </Button>
          </div>
          <div className="flex flex-wrap items-center gap-[var(--spacing-12)]">
            <Button>保存</Button>
            <Button>Save</Button>
            <Button>保存する</Button>
            <Button variant="secondary">保存して公開する</Button>
          </div>
        </Section>

        <Section
          id="inputs"
          title="Input"
          note="三档高度 32/36/40，含前置图标与快捷键提示；焦点为全局 3px 实色焦点环 + 描边变色。"
        >
          <div className="grid max-w-3xl gap-[var(--spacing-16)] sm:grid-cols-2">
            <label className="grid gap-[var(--spacing-8)]">
              <span className="text-sm font-semibold">标题</span>
              <Input placeholder="例如：如何整理一套内容规范" />
            </label>
            <label className="grid gap-[var(--spacing-8)]">
              <span className="text-sm font-semibold">搜索</span>
              <Input leadingIcon={<SearchIcon />} kbd="⌘K" placeholder="搜索内容" />
            </label>
            <label className="grid gap-[var(--spacing-8)]">
              <span className="text-sm font-semibold">错误态</span>
              <Input invalid defaultValue="非正式 slug" aria-describedby="input-error" />
              <span id="input-error" className="text-xs text-danger-ink">
                只能包含小写字母、数字与连字符
              </span>
            </label>
            <label className="grid gap-[var(--spacing-8)]">
              <span className="text-sm font-semibold">禁用 / 只读</span>
              <Input disabled defaultValue="不可编辑" />
              <Input readOnly defaultValue="只读但可复制" />
            </label>
          </div>
        </Section>

        <Section
          id="forms"
          title="Select / Textarea / Checkbox / Switch"
          note="表单基元与 Input 共用边框、底色和状态语义；三语文案横向生长而不截断。"
        >
          <div className="grid max-w-3xl gap-[var(--spacing-16)] sm:grid-cols-2">
            <label className="grid gap-[var(--spacing-8)]">
              <span className="text-sm font-semibold">栏目 / Column / カラム</span>
              <Select defaultValue="city">
                <option value="city">城市漫游</option>
                <option value="culture">Culture &amp; events</option>
                <option value="tech">テクノロジー観察</option>
              </Select>
            </label>
            <label className="grid gap-[var(--spacing-8)]">
              <span className="text-sm font-semibold">错误态 / Invalid</span>
              <Select invalid defaultValue="" aria-describedby="select-error">
                <option value="" disabled>
                  请选择
                </option>
                <option value="a">A</option>
              </Select>
              <span id="select-error" className="text-xs text-danger-ink">
                必填项
              </span>
            </label>
            <label className="grid gap-[var(--spacing-8)] sm:col-span-2">
              <span className="text-sm font-semibold">摘要</span>
              <Textarea rows={3} placeholder="用一两句话概括文章内容" />
            </label>
            <label className="grid gap-[var(--spacing-8)] sm:col-span-2">
              <span className="text-sm font-semibold">禁用 / 只读</span>
              <Textarea disabled defaultValue="不可编辑" rows={2} />
              <Textarea readOnly defaultValue="只读但可复制" rows={2} />
            </label>
          </div>
          <div className="grid max-w-3xl gap-[var(--spacing-12)]">
            <Checkbox label="评论需要审核后显示" description="关闭后新评论将立即公开" defaultChecked />
            <Checkbox label="Send an email when a new comment arrives" />
            <Checkbox label="新しいコメントをメールで通知する" disabled />
            <div className="flex flex-wrap items-center gap-[var(--spacing-16)]">
              <span className="flex items-center gap-[var(--spacing-8)] text-sm">
                <Switch checked={switchOn} onCheckedChange={setSwitchOn} aria-label="启用该权限" />
                {switchOn ? '已授予' : '未授予'}
              </span>
              <span className="flex items-center gap-[var(--spacing-8)] text-sm">
                <Switch checked={subscribed} onCheckedChange={setSubscribed} aria-label="Subscribe" />
                Subscribe
              </span>
              <span className="flex items-center gap-[var(--spacing-8)] text-sm">
                <Switch checked disabled aria-label="锁定" />
                ロック中
              </span>
            </div>
          </div>
        </Section>

        <Section
          id="cards"
          title="Card"
          note="elevated / flat / interactive；interactive 只做位移，不改阴影。"
        >
          <div className="grid gap-[var(--spacing-16)] md:grid-cols-3">
            <Card>
              <h3 className="text-lg font-semibold">elevated</h3>
              <p className="text-sm text-ink-secondary">默认卡片，shadow-e3。</p>
            </Card>
            <Card variant="flat" padding="sm">
              <h3 className="text-md font-semibold">flat</h3>
              <p className="text-sm text-ink-secondary">内嵌面板，shadow-e1。</p>
            </Card>
            <Card variant="interactive" padding="lg">
              <h3 className="text-lg font-semibold">interactive</h3>
              <p className="text-sm text-ink-secondary">hover 上移 2px，阴影不变。</p>
            </Card>
          </div>
        </Section>

        <Section
          id="pill"
          title="StatusPill"
          note="9 个状态按 statusTone 映射到 5 个语义族；状态用语义色，分类不用语义色。"
        >
          <div className="flex flex-wrap gap-[var(--spacing-8)]">
            {statuses.map((status) => (
              <StatusPill key={status} tone={statusTone[status]} title={status}>
                {status}
              </StatusPill>
            ))}
          </div>
          <div className="flex flex-wrap gap-[var(--spacing-8)]">
            <StatusPill size="sm">sm · 12px</StatusPill>
            <StatusPill size="md">md · 14px</StatusPill>
          </div>
        </Section>

        <Section
          id="badge"
          title="Badge"
          note="分类、角色与计数用辅助色；状态一律用 StatusPill，两族不互换。"
        >
          <div className="flex flex-wrap items-center gap-[var(--spacing-8)]">
            <Badge tone="pink">超级管理员</Badge>
            <Badge tone="apricot">文化现场</Badge>
            <Badge tone="blue">Editor</Badge>
            <Badge tone="mint">テクノロジー</Badge>
            <Badge tone="coral">选中</Badge>
            <Badge tone="neutral">中性</Badge>
            <Badge tone="accent" size="sm">
              3
            </Badge>
          </div>
          <div className="flex flex-wrap items-center gap-[var(--spacing-8)]">
            <Badge tone="blue" shape="tag">
              tag shape
            </Badge>
            <Badge tone="mint" size="sm">
              sm · 11px
            </Badge>
          </div>
        </Section>

        <Section
          id="tokens"
          title="令牌取样"
          note="下面每一格的背景都来自 @theme 的语义色令牌；切换主题时整组同步镜像。"
        >
          <div className="grid gap-[var(--spacing-12)] sm:grid-cols-2 lg:grid-cols-3">
            <Swatch label="bg-accent / text-on-accent" className="bg-accent" />
            <Swatch label="bg-success-surface" className="bg-success-surface" />
            <Swatch label="bg-warning-surface" className="bg-warning-surface" />
            <Swatch label="bg-danger-surface" className="bg-danger-surface" />
            <Swatch label="bg-info-surface" className="bg-info-surface" />
            <Swatch label="bg-sunken" className="bg-sunken" />
          </div>
        </Section>

        <Section
          id="i18n"
          title="三语容错"
          note="同一按钮在中文 / 英文 / 日文下横向生长；min-width 而非 width 保证不截断。"
        >
          <div className="flex flex-wrap items-center gap-[var(--spacing-12)]">
            <Button>发布文章</Button>
            <Button>Publish article</Button>
            <Button>記事を公開する</Button>
          </div>
        </Section>
      </main>
    </div>
  )
}
