import React from 'react';
import { ArrowRight, Minus, Plus, RefreshCw } from 'lucide-react';
import { ui } from '../../../shared/ui';
import type { ArticleDiff, ArticleFieldDiff, ArticleTag, MarkdownLineDiff } from '../model/types';

interface ArticleDiffPanelProps {
  diff: ArticleDiff | null;
  loading?: boolean;
  error?: string | null;
  compact?: boolean;
}

const fieldLabels: Record<string, string> = {
  title: '标题',
  summary: '摘要',
  slug: '短链',
  column: '栏目',
  columnId: '栏目',
  coverMediaId: '封面',
  accessPolicy: '访问策略',
  seo: 'SEO 设置',
  seoTitle: 'SEO 标题',
  seoDescription: 'SEO 描述',
  seoKeywords: 'SEO 关键词',
};

const sectionHeader = 'flex items-center justify-between gap-[var(--spacing-16)]';
const sectionTitle = 'text-sm font-medium text-fg';

function displayValue(value: unknown): string {
  if (value === null || value === undefined || value === '') return '未设置';
  if (Array.isArray(value)) return value.join('、') || '未设置';
  if (typeof value === 'object') {
    return Object.entries(value as Record<string, unknown>)
      .map(([key, item]) => `${key}: ${displayValue(item)}`)
      .join('；');
  }
  return String(value);
}

function tagLabel(tag: ArticleTag): string {
  return tag.name || `标签 #${tag.id}`;
}

function DiffField({ field }: { field: ArticleFieldDiff }) {
  const changed = field.changed ?? field.oldValue !== field.newValue;
  return (
    <div
      className={`grid grid-cols-[minmax(90px,0.7fr)_1fr_1fr] gap-[var(--spacing-12)] rounded-lg px-[var(--spacing-12)] py-[var(--spacing-8)] text-meta ${
        changed ? 'bg-warning-soft' : 'bg-raised'
      }`}
    >
      <div className="font-medium text-fg-2">{field.label || fieldLabels[field.field] || field.field}</div>
      <div className="min-w-0 text-fg-3 break-words">
        <span className="mr-[var(--spacing-6)] text-xs text-fg-3">线上</span>
        {displayValue(field.oldValue)}
      </div>
      <div className="min-w-0 text-fg break-words">
        <span className="mr-[var(--spacing-6)] text-xs text-fg-3">修订</span>
        {displayValue(field.newValue)}
      </div>
    </div>
  );
}

function LineDiff({ line }: { line: MarkdownLineDiff }) {
  const style = line.kind === 'ADDED'
    ? 'border-l-2 border-forest bg-forest-soft text-forest-deep'
    : line.kind === 'REMOVED'
      ? 'border-l-2 border-danger bg-danger-soft text-danger'
      : 'border-l-2 border-transparent text-fg-3';
  const prefix = line.kind === 'ADDED' ? '+' : line.kind === 'REMOVED' ? '-' : ' ';

  return (
    <div className={`px-[var(--spacing-12)] py-[var(--spacing-4)] font-mono text-xs leading-relaxed ${style}`}>
      {line.lines.map((text, index) => (
        <div key={`${line.kind}-${index}-${text}`} className="whitespace-pre-wrap break-words">
          <span className="mr-[var(--spacing-8)] select-none opacity-60">{prefix}</span>{text || ' '}
        </div>
      ))}
    </div>
  );
}

export const ArticleDiffPanel: React.FC<ArticleDiffPanelProps> = ({
  diff,
  loading = false,
  error = null,
  compact = false,
}) => {
  if (loading) {
    return (
      <div className={`${ui.card} flex items-center justify-center gap-[var(--spacing-8)] p-[var(--spacing-32)] text-sm text-fg-3`}>
        <RefreshCw className="w-[var(--spacing-16)] h-[var(--spacing-16)] animate-spin text-fg-3" strokeWidth={1.5} />
        正在加载版本差异
      </div>
    );
  }

  if (error) {
    return <div className={ui.noticeWarning}>{error}</div>;
  }

  if (!diff) {
    return <div className={`${ui.card} p-[var(--spacing-20)] text-sm text-fg-3`}>暂无可展示的版本差异</div>;
  }

  const fields = diff.fields || [];
  const body = diff.body || { baselineMarkdown: '', revisionMarkdown: '', lineDiffs: [] };
  const tags = diff.tags || { added: [], removed: [], current: [] };
  const lineDiffs = body.lineDiffs || [];
  const changedFieldCount = fields.filter(field => field.changed ?? field.oldValue !== field.newValue).length;

  return (
    <div className="space-y-[var(--spacing-24)]">
      <div className="flex flex-wrap items-center gap-[var(--spacing-8)]">
        <span className={sectionTitle}>版本差异</span>
        <span className={`${ui.tag} font-mono tabular-nums`}>线上 v{diff.publishedVersion ?? '—'}</span>
        <ArrowRight className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
        <span className={`${ui.tag} bg-forest-soft! text-forest! font-mono tabular-nums`}>
          修订 v{diff.revisionVersion ?? '—'}
        </span>
        {diff.publicationType && (
          <span className={ui.tag}>
            {diff.publicationType === 'INITIAL_PUBLICATION'
              ? '首次发布'
              : diff.publicationType === 'CONTENT_UPDATE'
                ? '线上内容更新'
                : '重新发布'}
          </span>
        )}
      </div>

      {!diff.baseline && (
        <div className={ui.noticeInfo}>当前文章尚无线上基准，以下字段均视为首次发布新增内容</div>
      )}

      {(fields.length > 0 || !diff.baseline) && (
        <section className="space-y-[var(--spacing-8)]">
          <div className={sectionHeader}>
            <h3 className={sectionTitle}>字段差异</h3>
            <span className={`${ui.hint} tabular-nums`}>{changedFieldCount} 项变化</span>
          </div>
          {fields.length > 0 ? (
            <div className="space-y-[var(--spacing-4)]">
              {fields.map((field, index) => <DiffField key={`${field.field}-${index}`} field={field} />)}
            </div>
          ) : (
            <div className="rounded-lg bg-raised px-[var(--spacing-12)] py-[var(--spacing-8)] text-meta text-fg-3">没有额外的结构化字段差异</div>
          )}
        </section>
      )}

      <section className="space-y-[var(--spacing-8)]">
        <div className={sectionHeader}>
          <h3 className={sectionTitle}>标签变化</h3>
          <span className={`${ui.hint} tabular-nums`}>当前 {tags.current.length} 个</span>
        </div>
        <div className="grid gap-[var(--spacing-8)] sm:grid-cols-2">
          <div className="rounded-lg border border-line p-[var(--spacing-12)]">
            <div className="mb-[var(--spacing-8)] flex items-center gap-[var(--spacing-6)] text-meta font-medium text-fg-2">
              <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-forest" strokeWidth={1.5} />
              <span>新增</span>
              <span className="tabular-nums text-fg-3">{tags.added.length}</span>
            </div>
            <div className="flex flex-wrap gap-[var(--spacing-4)]">
              {tags.added.length > 0 ? tags.added.map(tag => (
                <span key={`added-${tag.id}-${tag.name}`} className={`${ui.tag} bg-forest-soft! text-forest!`}>
                  #{tagLabel(tag)}
                </span>
              )) : <span className="text-xs text-fg-3">无</span>}
            </div>
          </div>
          <div className="rounded-lg border border-line p-[var(--spacing-12)]">
            <div className="mb-[var(--spacing-8)] flex items-center gap-[var(--spacing-6)] text-meta font-medium text-fg-2">
              <Minus className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-danger" strokeWidth={1.5} />
              <span>移除</span>
              <span className="tabular-nums text-fg-3">{tags.removed.length}</span>
            </div>
            <div className="flex flex-wrap gap-[var(--spacing-4)]">
              {tags.removed.length > 0 ? tags.removed.map(tag => (
                <span key={`removed-${tag.id}-${tag.name}`} className={`${ui.tag} bg-danger-soft! text-danger!`}>
                  #{tagLabel(tag)}
                </span>
              )) : <span className="text-xs text-fg-3">无</span>}
            </div>
          </div>
        </div>
      </section>

      <section className="space-y-[var(--spacing-8)]">
        <div className={sectionHeader}>
          <h3 className={sectionTitle}>正文逐行差异</h3>
          <span className={ui.hint}>已统一换行符</span>
        </div>
        <div className={`overflow-y-auto rounded-lg border border-line bg-surface py-[var(--spacing-4)] ${compact ? 'max-h-[calc(var(--spacing)*288)]' : 'max-h-[32rem]'}`}>
          {lineDiffs.length > 0 ? (
            lineDiffs.map((line, index) => <LineDiff key={`${line.kind}-${index}`} line={line} />)
          ) : (
            <div className="px-[var(--spacing-12)] py-[var(--spacing-8)] text-meta text-fg-3">正文没有可展示的行级差异</div>
          )}
        </div>
      </section>

      {!compact && (
        <div className="grid gap-[var(--spacing-8)] sm:grid-cols-2">
          <div className="rounded-lg bg-raised p-[var(--spacing-12)]">
            <div className="mb-[var(--spacing-8)] text-meta font-medium text-fg-2">线上完整正文</div>
            <pre className="max-h-[calc(var(--spacing)*192)] overflow-auto whitespace-pre-wrap break-words font-mono text-xs leading-relaxed text-fg-3">
              {body.baselineMarkdown || '无线上基准'}
            </pre>
          </div>
          <div className="rounded-lg bg-raised p-[var(--spacing-12)]">
            <div className="mb-[var(--spacing-8)] text-meta font-medium text-fg-2">修订完整正文</div>
            <pre className="max-h-[calc(var(--spacing)*192)] overflow-auto whitespace-pre-wrap break-words font-mono text-xs leading-relaxed text-fg-2">
              {body.revisionMarkdown || '无修订正文'}
            </pre>
          </div>
        </div>
      )}
    </div>
  );
};
