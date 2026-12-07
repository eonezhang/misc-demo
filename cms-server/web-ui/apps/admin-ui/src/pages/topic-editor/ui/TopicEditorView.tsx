import { useState } from 'react';
import { Button, Input, Select, Textarea, TopicRenderer } from '@cms/components';
import { Link } from 'react-router-dom';
import type { MediaItem } from '../../../entities/media';
import type { AdminTopic, TopicArticleCandidate, TopicBlock, TopicBlockType, TopicDocument, TopicLink, TopicPreview } from '../../../entities/topic';
import { MediaPickerModal } from '../../../features/pick-media/ui/MediaPickerModal';
import { PageHeader } from '../../../shared/ui';
import { addSection, createBlock, duplicateSection, moveSection, removeSection, updateBlock, updateSection } from '../model/topicDocument';
import type { SaveState } from '../model/useTopicWorkspace';
import type { TopicValidationError } from '../model/topicValidation';

export interface MediaTarget {
  blockKey?: string;
  field: 'cover' | 'image' | 'media' | 'card' | 'share';
  itemIndex?: number;
}
interface ArticleOption { id: number; title: string }
interface ArticleSearch {
  query: string;
  page: number;
  totalPages: number;
  loading: boolean;
  titles: Record<number, string>;
  onQueryChange: (query: string) => void;
  onPageChange: (page: number) => void;
}
interface Props {
  siteCode: string;
  topic: AdminTopic | null;
  document: TopicDocument;
  version: number;
  saveState: SaveState;
  message: string | null;
  editable: boolean;
  canSubmit: boolean;
  canWithdrawSubmission: boolean;
  preview: TopicPreview | null;
  previewKind: 'draft' | 'published' | null;
  rejectionReason: string | null;
  onPreviewPublished?: () => void;
  validationError: TopicValidationError | null;
  selectedBlockKey: string | null;
  availableArticles: TopicArticleCandidate[];
  articleTitles: Record<number, string>;
  articleQuery: string;
  onArticleQueryChange: (query: string) => void;
  articlePage: number;
  articleTotalPages: number;
  articlesLoading: boolean;
  onArticlePageChange: (page: number) => void;
  onSelectBlock: (key: string | null) => void;
  onChange: (change: (previous: TopicDocument) => TopicDocument) => void;
  onSave: () => void;
  onSubmit: () => void;
  onWithdrawSubmission: () => void;
  onPreview: () => void;
  onMedia: (media: MediaItem, target: MediaTarget) => void;
}

const blockTypes: TopicBlockType[] = ['HERO', 'RICH_TEXT', 'MEDIA', 'ARTICLE_LIST', 'PROMOTION', 'ACTION_GROUP'];
const typeLabel: Record<TopicBlockType, string> = {
  HERO: '主视觉', RICH_TEXT: '富文本', MEDIA: '媒体', ARTICLE_LIST: '文章列表',
  PROMOTION: '推广卡', ACTION_GROUP: '行动按钮',
};
const field = 'mb-[var(--spacing-16)] block text-sm font-medium';
const hint = 'mb-[var(--spacing-6)] block text-xs font-normal text-ink-tertiary';
const panel = 'rounded-lg border border-border-subtle bg-surface p-[var(--spacing-16)]';

function TextField({ label, value, onChange, disabled, multiline = false, placeholder, id }: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  disabled: boolean;
  multiline?: boolean;
  placeholder?: string;
  id?: string;
}) {
  return <label className={field}>
    <span className={hint}>{label}</span>
    {multiline
      ? <Textarea id={id} value={value} onChange={event => onChange(event.target.value)} disabled={disabled} placeholder={placeholder} rows={5} />
      : <Input id={id} value={value} onChange={event => onChange(event.target.value)} disabled={disabled} placeholder={placeholder} />}
  </label>;
}

function moveItem<T>(items: T[], index: number, delta: number): T[] {
  const target = index + delta;
  if (target < 0 || target >= items.length) return items;
  const result = [...items];
  [result[index], result[target]] = [result[target], result[index]];
  return result;
}

function useItemKeys<T>(items: readonly T[]): string[] {
  const [previous, setPrevious] = useState<{ source: readonly T[]; rows: readonly { item: T; key: string }[] }>(() => ({
    source: items,
    rows: items.map(item => ({ item, key: crypto.randomUUID() })),
  }));
  if (previous.source === items) return previous.rows.map(row => row.key);
  const used = new Set<string>();
  const rows = items.map((item, index) => {
    let match = previous.rows.find(row => row.item === item && !used.has(row.key));
    if (!match && previous.rows[index] && !used.has(previous.rows[index].key)) match = previous.rows[index];
    if (!match) match = previous.rows.find(row => !items.includes(row.item) && !used.has(row.key));
    const row = { item, key: match?.key ?? crypto.randomUUID() };
    used.add(row.key);
    return row;
  });
  setPrevious({ source: items, rows });
  return rows.map(row => row.key);
}

function LinkFields({ link, onChange, disabled }: {
  link: TopicLink | null;
  onChange: (link: TopicLink | null) => void;
  disabled: boolean;
}) {
  return <>
    <TextField label="链接文字" value={link?.label ?? ''} onChange={label => onChange({ label, target: link?.target ?? '' })} disabled={disabled} />
    <TextField label="链接地址" value={link?.target ?? ''} onChange={target => onChange({ label: link?.label ?? '', target })} disabled={disabled} placeholder="/articles/example 或 https://…" />
  </>;
}

function LinksEditor({ links = [], onChange, disabled, maximum = 3, id }: {
  links?: TopicLink[];
  onChange: (links: TopicLink[]) => void;
  disabled: boolean;
  maximum?: number;
  id?: string;
}) {
  const keys = useItemKeys(links);
  return <fieldset id={id} tabIndex={-1} className="mb-[var(--spacing-16)] rounded-lg border border-border-subtle p-[var(--spacing-12)]">
    <legend className="px-[var(--spacing-4)] text-xs font-semibold">链接与按钮</legend>
    {links.map((link, index) => <div className="mb-[var(--spacing-8)] grid gap-[var(--spacing-8)] sm:grid-cols-[1fr_1fr_auto]" key={keys[index]}>
      <Input aria-label={`链接 ${index + 1} 文字`} value={link.label} onChange={event => onChange(links.map((item, i) => i === index ? { ...item, label: event.target.value } : item))} disabled={disabled} />
      <Input aria-label={`链接 ${index + 1} 地址`} value={link.target} onChange={event => onChange(links.map((item, i) => i === index ? { ...item, target: event.target.value } : item))} disabled={disabled} placeholder="/articles/example 或 https://…" />
      <Button variant="ghost" size="sm" disabled={disabled} onClick={() => onChange(links.filter((_item, i) => i !== index))}>删除</Button>
    </div>)}
    <Button variant="secondary" size="sm" disabled={disabled || links.length >= maximum} onClick={() => onChange([...links, { label: '', target: '' }])}>添加链接</Button>
  </fieldset>;
}

function ArticlePicker({ selectedIds, options, disabled, onChange, search, id }: {
  selectedIds: number[];
  options: ArticleOption[];
  disabled: boolean;
  onChange: (ids: number[]) => void;
  search: ArticleSearch;
  id: string;
}) {
  return <fieldset id={id} tabIndex={-1} className="mb-[var(--spacing-16)]">
    <legend className="mb-[var(--spacing-8)] text-sm font-semibold">已上线文章与展示顺序</legend>
    <Input type="search" aria-label="搜索站内文章" placeholder="按文章标题搜索" value={search.query} onChange={event => search.onQueryChange(event.target.value)} disabled={disabled} />
    <p className="my-[var(--spacing-8)] text-xs text-ink-tertiary" role="status">{search.loading ? '正在搜索文章…' : '仅显示当前已上线文章；公开读取时若文章撤回，将只省略对应卡片。'}</p>
    <div className="grid max-h-[calc(var(--spacing)*240)] gap-[var(--spacing-8)] overflow-y-auto">
      {options.map(article => <label className="flex items-start gap-[var(--spacing-8)] rounded-md border border-border-subtle p-[var(--spacing-8)] text-sm" key={article.id}>
        <input type="checkbox" disabled={disabled || (!selectedIds.includes(article.id) && selectedIds.length >= 20)} checked={selectedIds.includes(article.id)} onChange={event => onChange(event.target.checked ? [...selectedIds, article.id] : selectedIds.filter(id => id !== article.id))} />
        <span>{article.title}</span>
      </label>)}
      {!options.length && !search.loading ? <p className="text-sm text-ink-tertiary">没有匹配的已上线文章</p> : null}
    </div>
    {search.totalPages > 1 ? <nav className="mt-[var(--spacing-8)] flex items-center gap-[var(--spacing-8)]" aria-label="文章候选分页">
      <Button variant="ghost" size="sm" disabled={search.page === 0} onClick={() => search.onPageChange(search.page - 1)}>上一页文章</Button>
      <span className="text-xs">{search.page + 1} / {search.totalPages}</span>
      <Button variant="ghost" size="sm" disabled={search.page >= search.totalPages - 1} onClick={() => search.onPageChange(search.page + 1)}>下一页文章</Button>
    </nav> : null}
    <ol className="mt-[var(--spacing-12)] space-y-[var(--spacing-8)]" aria-label="已选文章顺序">
      {selectedIds.map((id, index) => <li className="flex flex-wrap items-center gap-[var(--spacing-4)] text-sm" key={id}>
        <span className="min-w-0 flex-1">{index + 1}. {search.titles[id] ?? `文章 #${id}（暂不可见）`}</span>
        <Button variant="ghost" size="sm" disabled={disabled || index === 0} onClick={() => onChange(moveItem(selectedIds, index, -1))}>上移</Button>
        <Button variant="ghost" size="sm" disabled={disabled || index === selectedIds.length - 1} onClick={() => onChange(moveItem(selectedIds, index, 1))}>下移</Button>
        <Button variant="ghost" size="sm" disabled={disabled} onClick={() => onChange(selectedIds.filter(value => value !== id))}>移除</Button>
      </li>)}
    </ol>
  </fieldset>;
}

function BlockEditor({ block, disabled, onChange, onMedia, articleOptions, articleSearch }: {
  block: TopicBlock;
  disabled: boolean;
  onChange: (patch: Partial<TopicBlock>) => void;
  onMedia: (target: MediaTarget) => void;
  articleOptions: TopicArticleCandidate[];
  articleSearch: ArticleSearch;
}) {
  const mediaKeys = useItemKeys(block.items ?? []);
  const cardKeys = useItemKeys(block.cards ?? []);
  return <div className="space-y-[var(--spacing-4)]">
    {block.type === 'HERO' ? <>
      <TextField label="眉题" value={block.eyebrow ?? ''} onChange={eyebrow => onChange({ eyebrow })} disabled={disabled} />
      <TextField id={`topic-block-${block.key}-title`} label="主标题" value={block.title ?? ''} onChange={title => onChange({ title })} disabled={disabled} />
      <TextField label="描述" value={block.description ?? ''} onChange={description => onChange({ description })} disabled={disabled} multiline />
      <TextField label="主图替代文本" value={block.imageAlt ?? ''} onChange={imageAlt => onChange({ imageAlt })} disabled={disabled} />
      <Button variant="secondary" size="sm" disabled={disabled} onClick={() => onMedia({ blockKey: block.key, field: 'image' })}>选择主视觉图片</Button>
      <LinksEditor links={block.links} maximum={2} onChange={links => onChange({ links })} disabled={disabled} />
    </> : <TextField label="区块标题" value={block.heading ?? ''} onChange={heading => onChange({ heading })} disabled={disabled} />}
    {block.type === 'HERO' || block.type === 'ACTION_GROUP' ? <label className={field}><span className={hint}>内容对齐</span><Select value={block.alignment ?? 'LEFT'} disabled={disabled} onChange={event => onChange({ alignment: event.target.value })}><option value="LEFT">左对齐</option><option value="CENTER">居中</option><option value="RIGHT">右对齐</option></Select></label> : null}
    {block.type === 'RICH_TEXT' ? <TextField id={`topic-block-${block.key}-bodyMarkdown`} label="Markdown 正文（公开 HTML 由服务端净化生成）" value={block.bodyMarkdown ?? ''} onChange={bodyMarkdown => onChange({ bodyMarkdown })} disabled={disabled} multiline /> : null}
    {block.type === 'ARTICLE_LIST' || block.type === 'ACTION_GROUP' ? <TextField label="描述" value={block.description ?? ''} onChange={description => onChange({ description })} disabled={disabled} /> : null}
    {block.type === 'ACTION_GROUP' ? <LinksEditor id={`topic-block-${block.key}-links`} links={block.links} onChange={links => onChange({ links })} disabled={disabled} /> : null}
    {block.type === 'ARTICLE_LIST' ? <>
      <label className={field}><span className={hint}>文章布局</span><Select value={block.layout ?? 'GRID'} disabled={disabled} onChange={event => onChange({ layout: event.target.value })}><option value="GRID">网格</option><option value="LIST">列表</option></Select></label>
      <ArticlePicker id={`topic-block-${block.key}-articleIds`} selectedIds={block.articleIds ?? []} options={articleOptions} disabled={disabled} onChange={articleIds => onChange({ articleIds })} search={articleSearch} />
    </> : null}
    {block.type === 'MEDIA' ? <>
      <label className={field}><span className={hint}>媒体布局</span><Select value={block.display ?? 'GRID'} disabled={disabled} onChange={event => onChange({ display: event.target.value })}><option value="GRID">网格</option><option value="SINGLE">单项</option></Select></label>
      <div className="grid gap-[var(--spacing-8)]">{block.items?.map((item, index) => <div className="rounded-md border border-border-subtle p-[var(--spacing-12)]" key={mediaKeys[index]}>
        <p className="mb-[var(--spacing-8)] text-sm">媒体 #{item.mediaId ?? '未选择'}</p>
        <Button variant="secondary" size="sm" disabled={disabled} onClick={() => onMedia({ blockKey: block.key, field: 'media', itemIndex: index })}>替换媒体</Button>
        <TextField label="替代文本" value={item.alt} onChange={alt => onChange({ items: block.items?.map((value, i) => i === index ? { ...value, alt } : value) })} disabled={disabled} />
        <TextField label="说明" value={item.caption} onChange={caption => onChange({ items: block.items?.map((value, i) => i === index ? { ...value, caption } : value) })} disabled={disabled} />
        <LinkFields link={item.link} disabled={disabled} onChange={link => onChange({ items: block.items?.map((value, i) => i === index ? { ...value, link } : value) })} />
        <Button variant="ghost" size="sm" disabled={disabled} onClick={() => onChange({ items: block.items?.filter((_value, i) => i !== index) })}>移除媒体</Button>
      </div>)}</div>
      <Button id={`topic-block-${block.key}-items`} variant="secondary" size="sm" disabled={disabled || (block.items?.length ?? 0) >= 6} onClick={() => onMedia({ blockKey: block.key, field: 'media' })}>添加图片或视频</Button>
    </> : null}
    {block.type === 'PROMOTION' ? <>{block.cards?.map((card, index) => <div className="mb-[var(--spacing-12)] rounded-md border border-border-subtle p-[var(--spacing-12)]" key={cardKeys[index]}>
      <TextField label="推广标题" value={card.title} onChange={title => onChange({ cards: block.cards?.map((value, i) => i === index ? { ...value, title } : value) })} disabled={disabled} />
      <TextField label="推广描述" value={card.description} onChange={description => onChange({ cards: block.cards?.map((value, i) => i === index ? { ...value, description } : value) })} disabled={disabled} multiline />
      <TextField label="展示价格（人工文本，不实时同步商品价格）" value={card.displayPrice} onChange={displayPrice => onChange({ cards: block.cards?.map((value, i) => i === index ? { ...value, displayPrice } : value) })} disabled={disabled} />
      <Button variant="secondary" size="sm" disabled={disabled} onClick={() => onMedia({ blockKey: block.key, field: 'card', itemIndex: index })}>选择推广卡图片</Button>
      <TextField label="推广图替代文本" value={card.alt} onChange={alt => onChange({ cards: block.cards?.map((value, i) => i === index ? { ...value, alt } : value) })} disabled={disabled} />
      <LinkFields link={card.link} disabled={disabled} onChange={link => onChange({ cards: block.cards?.map((value, i) => i === index ? { ...value, link } : value) })} />
      <Button variant="ghost" size="sm" disabled={disabled} onClick={() => onChange({ cards: block.cards?.filter((_value, i) => i !== index) })}>删除推广卡</Button>
    </div>)}
      <Button id={`topic-block-${block.key}-cards`} variant="secondary" size="sm" disabled={disabled || (block.cards?.length ?? 0) >= 6} onClick={() => onChange({ cards: [...(block.cards ?? []), { title: '', description: '', displayPrice: '', mediaId: null, alt: '', link: null }] })}>添加推广卡</Button>
    </> : null}
  </div>;
}

export function TopicEditorView(props: Props) {
  const { document, topic, editable, preview, selectedBlockKey, onChange } = props;
  const [mediaTarget, setMediaTarget] = useState<MediaTarget | null>(null);
  const [previewWidth, setPreviewWidth] = useState<'100%' | '768px' | '375px'>('100%');
  const [copied, setCopied] = useState(false);
  const selected = document.sections.flatMap(section => [section.primary, section.secondary]).find(block => block?.key === selectedBlockKey) ?? null;
  const selectedSection = selected ? document.sections.find(section => section.primary?.key === selected.key || section.secondary?.key === selected.key) : undefined;
  const filterType = mediaTarget?.field === 'media' ? undefined : 'IMAGE';
  return <div className="space-y-[var(--spacing-20)]">
    <PageHeader title={topic ? `专题：${topic.title || '未命名'}` : '新建专题'} description="以结构化区块搭建独立落地页；草稿保存不会改变当前线上版本。" actions={<div className="flex flex-wrap gap-[var(--spacing-8)]">
      <Button variant="secondary" disabled={!topic || !editable || props.saveState === 'saving'} onClick={props.onPreview}>预览未保存内容</Button>
      {props.onPreviewPublished ? <Button variant="secondary" disabled={props.saveState === 'saving'} onClick={props.onPreviewPublished}>预览当前公开版本</Button> : null}
      <Button variant="secondary" disabled={!editable || props.saveState === 'saving'} onClick={props.onSave}>保存草稿</Button>
      <Button disabled={!props.canSubmit || ['conflict', 'error'].includes(props.saveState)} onClick={props.onSubmit}>提交审核</Button>
      {props.canWithdrawSubmission ? <Button variant="secondary" disabled={props.saveState === 'saving'} onClick={props.onWithdrawSubmission}>撤回提审</Button> : null}
    </div>} />
    {props.rejectionReason ? <p className="rounded-md border border-danger p-[var(--spacing-12)] text-sm text-danger" role="alert">打回理由：{props.rejectionReason}</p> : null}
    {props.validationError ? <p className="rounded-md border border-danger p-[var(--spacing-12)] text-sm text-danger" role="alert">{props.validationError.message}</p> : null}
    <p className="text-sm text-ink-secondary" role="status">{props.message ?? (props.saveState === 'dirty' ? '有未保存修改，将在 2 秒后自动保存' : props.saveState === 'saving' ? '正在保存…' : topic ? `v${props.version} · ${topic.reviewState === 'IN_REVIEW' || topic.reviewState === 'APPROVED' ? '内容已锁定，只读' : '所有修改已保存'}` : '首次保存后创建专题')}</p>
    {props.saveState === 'conflict' ? <div className="flex flex-wrap gap-[var(--spacing-8)] rounded-lg border border-warning p-[var(--spacing-12)]" role="alert"><Button size="sm" variant="secondary" onClick={() => { void navigator.clipboard.writeText(JSON.stringify(document, null, 2)).then(() => setCopied(true)); }}>{copied ? '本地草稿已复制' : '复制本地草稿'}</Button><Button size="sm" variant="secondary" onClick={() => window.location.reload()}>查看服务器新版本</Button></div> : null}
    {topic?.warnings.length ? <section className={panel} aria-label="引用警告"><h2 className="mb-[var(--spacing-8)] text-sm font-semibold">保存成功，但以下引用需要处理</h2><ul className="text-sm text-warning">{topic.warnings.map(warning => <li key={`${warning.code}:${warning.referenceId}`}>{warning.code} · 引用 #{warning.referenceId ?? '未知'}</li>)}</ul></section> : null}
    <div className="grid items-start gap-[var(--spacing-16)] xl:grid-cols-[minmax(180px,.65fr)_minmax(320px,1.25fr)_minmax(320px,1fr)]">
      <aside className={panel} aria-label="专题大纲">
        <h2 className="mb-[var(--spacing-12)] text-sm font-semibold">页面大纲</h2>
        <button type="button" className="mb-[var(--spacing-12)] text-sm text-accent" onClick={() => props.onSelectBlock(null)}>专题设置与 SEO</button>
        <div id="topic-add-block" tabIndex={-1} className="grid grid-cols-2 gap-[var(--spacing-6)]">{blockTypes.map(type => <Button key={type} variant="ghost" size="sm" disabled={!editable} onClick={() => { const sectionKey = crypto.randomUUID(); onChange(previous => { const added = addSection(previous, type); return { ...added, sections: added.sections.map((section, index) => index === added.sections.length - 1 ? { ...section, key: sectionKey } : section) }; }); props.onSelectBlock(null); }}>＋ {typeLabel[type]}</Button>)}</div>
        <ol className="mt-[var(--spacing-16)] space-y-[var(--spacing-12)]">{document.sections.map((section, index) => <li key={section.key} className="rounded-md border border-border-subtle p-[var(--spacing-8)]">
          {[section.primary, section.secondary].map((block, slot) => block ? <button type="button" className="mb-[var(--spacing-8)] w-full text-left text-sm font-medium" key={block.key} onClick={() => props.onSelectBlock(block.key)}>{index + 1}.{slot + 1} {typeLabel[block.type]}</button> : null)}
          <div className="flex flex-wrap gap-[var(--spacing-4)]"><Button variant="ghost" size="sm" disabled={!editable || index === 0} onClick={() => onChange(previous => moveSection(previous, section.key, -1))} aria-label={`上移第 ${index + 1} 区块`}>上移</Button><Button variant="ghost" size="sm" disabled={!editable || index === document.sections.length - 1} onClick={() => onChange(previous => moveSection(previous, section.key, 1))} aria-label={`下移第 ${index + 1} 区块`}>下移</Button><Button variant="ghost" size="sm" disabled={!editable} onClick={() => onChange(previous => duplicateSection(previous, section.key))}>复制</Button><Button variant="ghost" size="sm" disabled={!editable} onClick={() => { onChange(previous => removeSection(previous, section.key)); if (selectedSection?.key === section.key) props.onSelectBlock(null); }}>删除</Button></div>
        </li>)}</ol>
      </aside>
      <section className={`min-w-0 ${panel}`} aria-label="受控预览">
        <label className={field}><span className={hint}>预览宽度</span><Select value={previewWidth} onChange={event => setPreviewWidth(event.target.value as typeof previewWidth)}><option value="100%">桌面</option><option value="768px">平板</option><option value="375px">手机</option></Select></label>
        <p className="mb-[var(--spacing-12)] text-xs text-ink-tertiary">引用内容以实时公开状态为准；修改后请重新生成服务端安全预览。</p>
        {preview ? <p className="mb-[var(--spacing-8)] text-xs font-semibold text-ink-secondary">{props.previewKind === 'published' ? '当前公开版本预览' : '未保存内容预览'}</p> : null}
        {preview ? <div className="mx-auto overflow-x-auto transition-[max-width]" style={{ maxWidth: previewWidth }}><TopicRenderer topic={preview} onBlockSelect={editable ? props.onSelectBlock : undefined} selectedBlockKey={selectedBlockKey} LinkComponent={({ href, children, ...rest }) => <Link to={href} {...rest}>{children}</Link>} /></div> : <div className="grid min-h-[calc(var(--spacing)*240)] place-items-center text-sm text-ink-tertiary">{topic ? '点击“预览未保存内容”生成安全预览' : '保存专题后即可预览'}</div>}
      </section>
      <section className={panel} aria-label="字段表单">
        <h2 className="mb-[var(--spacing-16)] text-sm font-semibold">{selected ? `编辑${typeLabel[selected.type]}` : '专题设置'}</h2>
        {selected ? <>
          {selectedSection ? <label className={field}><span className={hint}>所属 Section 布局</span><Select disabled={!editable} value={selectedSection.layout} onChange={event => onChange(previous => {
            const section = previous.sections.find(item => item.key === selectedSection.key);
            return section ? updateSection(previous, section.key, { layout: event.target.value as 'SINGLE' | 'SPLIT', secondary: event.target.value === 'SPLIT' ? section.secondary ?? createBlock('RICH_TEXT') : null }) : previous;
          })}><option value="SINGLE">单栏</option><option value="SPLIT">双栏</option></Select></label> : null}
          {selectedSection ? <label className={field}><span className={hint}>Section 背景</span><Select disabled={!editable} value={selectedSection.background ?? 'DEFAULT'} onChange={event => onChange(previous => updateSection(previous, selectedSection.key, { background: event.target.value as 'DEFAULT' | 'MUTED' | 'ACCENT_SOFT' }))}><option value="DEFAULT">默认</option><option value="MUTED">柔和底色</option><option value="ACCENT_SOFT">浅色强调</option></Select></label> : null}
          {selectedSection?.secondary ? <label className={field}><span className={hint}>编辑槽位</span><Select aria-label="编辑槽位" value={selectedSection.primary?.key === selected.key ? 'primary' : 'secondary'} onChange={event => props.onSelectBlock(selectedSection[event.target.value as 'primary' | 'secondary']?.key ?? null)}><option value="primary">{typeLabel[selectedSection.primary?.type ?? 'RICH_TEXT']}</option><option value="secondary">{typeLabel[selectedSection.secondary.type]}</option></Select></label> : null}
          <BlockEditor key={selected.key} block={selected} disabled={!editable} onChange={patch => onChange(previous => updateBlock(previous, selected.key, patch))} onMedia={setMediaTarget} articleOptions={props.availableArticles} articleSearch={{ query: props.articleQuery, page: props.articlePage, totalPages: props.articleTotalPages, loading: props.articlesLoading, titles: props.articleTitles, onQueryChange: props.onArticleQueryChange, onPageChange: props.onArticlePageChange }} />
          <Button variant="secondary" size="sm" onClick={() => props.onSelectBlock(null)}>返回专题设置</Button>
        </> : <>
          <TextField id="topic-title" label="专题标题" value={document.title} onChange={title => onChange(previous => ({ ...previous, title }))} disabled={!editable} />
          <TextField id="topic-slug" label="Slug（上线后不可改）" value={document.slug ?? ''} onChange={slug => onChange(previous => ({ ...previous, slug }))} disabled={!editable || topic?.publicationState === 'PUBLISHED'} placeholder="spring-report" />
          <TextField label="摘要" value={document.summary} onChange={summary => onChange(previous => ({ ...previous, summary }))} disabled={!editable} multiline />
          <label className={field}><span className={hint}>内容宽度</span><Select value={document.presentation.width ?? 'NORMAL'} disabled={!editable} onChange={event => onChange(previous => ({ ...previous, presentation: { ...previous.presentation, width: event.target.value } }))}><option value="NORMAL">标准</option><option value="WIDE">宽屏</option></Select></label>
          <p className="mb-[var(--spacing-8)] text-xs text-ink-tertiary">专题封面 #{document.coverMediaId ?? '未选择'}</p>
          <Button variant="secondary" size="sm" disabled={!editable} onClick={() => setMediaTarget({ field: 'cover' })}>选择专题封面</Button>
          <TextField label="SEO 标题" value={document.seo.title ?? ''} onChange={title => onChange(previous => ({ ...previous, seo: { ...previous.seo, title } }))} disabled={!editable} />
          <TextField label="SEO 描述" value={document.seo.description ?? ''} onChange={description => onChange(previous => ({ ...previous, seo: { ...previous.seo, description } }))} disabled={!editable} multiline />
          <TextField label="SEO 关键词（逗号分隔）" value={document.seo.keywords?.join(', ') ?? ''} onChange={keywords => onChange(previous => ({ ...previous, seo: { ...previous.seo, keywords: keywords.split(/[,，]/).map(item => item.trim()).filter(Boolean) } }))} disabled={!editable} />
          <p className="mb-[var(--spacing-8)] text-xs text-ink-tertiary">分享图 #{document.seo.shareImageMediaId ?? '未选择'}</p>
          <Button variant="secondary" size="sm" disabled={!editable} onClick={() => setMediaTarget({ field: 'share' })}>选择分享图</Button>
        </>}
      </section>
    </div>
    <MediaPickerModal siteCode={props.siteCode} isOpen={mediaTarget !== null} filterType={filterType} onClose={() => setMediaTarget(null)} onSelect={media => { if (mediaTarget) props.onMedia(media, mediaTarget); }} />
  </div>;
}
