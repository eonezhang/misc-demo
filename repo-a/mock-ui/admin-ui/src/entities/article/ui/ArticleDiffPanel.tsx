import React from 'react';
import { ArrowDown, ArrowUp, Minus, Plus, RefreshCw } from 'lucide-react';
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
  slug: 'Slug',
  column: '栏目',
  columnId: '栏目',
  coverMediaId: '封面',
  accessPolicy: '访问策略',
  seo: 'SEO 设置',
  seoTitle: 'SEO 标题',
  seoDescription: 'SEO 描述',
  seoKeywords: 'SEO 关键词',
};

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
    <div className={`grid grid-cols-[minmax(90px,0.7fr)_1fr_1fr] gap-2 rounded-lg border p-2.5 text-[11px] ${
      changed ? 'border-amber-200 bg-amber-50/60' : 'border-[#e5ece2] bg-[#fafcf9]'
    }`}>
      <div className="font-semibold text-[#536b56]">{field.label || fieldLabels[field.field] || field.field}</div>
      <div className="min-w-0 text-[#8c625c] break-words">
        <span className="mr-1 text-[10px] uppercase text-[#a98a83]">线上</span>
        {displayValue(field.oldValue)}
      </div>
      <div className="min-w-0 text-forest-dark break-words">
        <span className="mr-1 text-[10px] uppercase text-[#6b8a6d]">Revision</span>
        {displayValue(field.newValue)}
      </div>
    </div>
  );
}

function LineDiff({ line }: { line: MarkdownLineDiff }) {
  const style = line.kind === 'ADDED'
    ? 'border-l-2 border-forest bg-[#edf7ee] text-[#2c6339]'
    : line.kind === 'REMOVED'
      ? 'border-l-2 border-red-400 bg-[#fff3f3] text-[#944040]'
      : 'border-l-2 border-[#d9e3d6] bg-white text-[#647668]';
  const prefix = line.kind === 'ADDED' ? '+' : line.kind === 'REMOVED' ? '-' : ' ';

  return (
    <div className={`px-3 py-1 font-mono text-[11px] leading-relaxed ${style}`}>
      {line.lines.map((text, index) => (
        <div key={`${line.kind}-${index}-${text}`} className="whitespace-pre-wrap break-words">
          <span className="mr-2 select-none opacity-60">{prefix}</span>{text || ' '}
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
      <div className="flex items-center justify-center gap-2 rounded-xl border border-[#e2ebd9] bg-white p-8 text-xs text-[#718573]">
        <RefreshCw className="h-4 w-4 animate-spin text-forest" />
        正在加载版本差异...
      </div>
    );
  }

  if (error) {
    return (
      <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-xs text-amber-900">
        {error}
      </div>
    );
  }

  if (!diff) {
    return (
      <div className="rounded-xl border border-[#e2ebd9] bg-white p-5 text-xs text-[#718573]">
        暂无可展示的版本差异。
      </div>
    );
  }

  const fields = diff.fields || [];
  const body = diff.body || { baselineMarkdown: '', revisionMarkdown: '', lineDiffs: [] };
  const tags = diff.tags || { added: [], removed: [], current: [] };
  const lineDiffs = body.lineDiffs || [];
  const changedFieldCount = fields.filter(field => field.changed ?? field.oldValue !== field.newValue).length;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2 rounded-xl border border-[#dfe9da] bg-[#f7faf5] p-3 text-[11px]">
        <span className="font-semibold text-ink">版本差异</span>
        <span className="rounded-full bg-white px-2 py-1 font-mono text-[#647668] border border-[#e0e8dc]">
          线上 v{diff.publishedVersion ?? '—'}
        </span>
        <ArrowDown className="h-3.5 w-3.5 text-[#92a594]" />
        <span className="rounded-full bg-forest px-2 py-1 font-mono text-white">
          Revision v{diff.revisionVersion ?? '—'}
        </span>
        {diff.publicationType && (
          <span className="rounded-full border border-blue-200 bg-blue-50 px-2 py-1 font-semibold text-blue-700">
            {diff.publicationType === 'INITIAL_PUBLICATION'
              ? '首次发布'
              : diff.publicationType === 'CONTENT_UPDATE'
                ? '线上内容更新'
                : '重新发布'}
          </span>
        )}
      </div>

      {!diff.baseline && (
        <div className="rounded-lg border border-blue-200 bg-blue-50 px-3 py-2 text-[11px] text-blue-800">
          当前文章尚无线上基准，下面的字段均视为首次发布新增内容。
        </div>
      )}

      {(fields.length > 0 || !diff.baseline) && (
        <section className="space-y-2">
          <div className="flex items-center justify-between text-xs font-bold text-ink">
            <span>字段差异</span>
            <span className="text-[10px] font-normal text-[#819282]">{changedFieldCount} 项变化</span>
          </div>
          {fields.length > 0 ? (
            <div className="space-y-1.5">
              {fields.map((field, index) => <DiffField key={`${field.field}-${index}`} field={field} />)}
            </div>
          ) : (
            <div className="rounded-lg bg-[#fafcf9] p-3 text-[11px] text-[#718573]">没有额外的结构化字段差异。</div>
          )}
        </section>
      )}

      <section className="space-y-2">
        <div className="flex items-center justify-between text-xs font-bold text-ink">
          <span>标签变化</span>
          <span className="text-[10px] font-normal text-[#819282]">当前 {tags.current.length} 个</span>
        </div>
        <div className="grid gap-2 sm:grid-cols-2">
          <div className="rounded-lg border border-[#d9eadb] bg-[#f3faf4] p-3">
            <div className="mb-1 flex items-center gap-1 text-[11px] font-semibold text-forest-dark">
              <Plus className="h-3 w-3" /> 新增 ({tags.added.length})
            </div>
            <div className="flex flex-wrap gap-1">
              {tags.added.length > 0 ? tags.added.map(tag => (
                <span key={`added-${tag.id}-${tag.name}`} className="rounded-full bg-white px-2 py-0.5 text-[10px] text-forest border border-[#cfe4d1]">#{tagLabel(tag)}</span>
              )) : <span className="text-[10px] text-[#829385]">无</span>}
            </div>
          </div>
          <div className="rounded-lg border border-[#f1d7d7] bg-[#fff7f7] p-3">
            <div className="mb-1 flex items-center gap-1 text-[11px] font-semibold text-red-700">
              <Minus className="h-3 w-3" /> 移除 ({tags.removed.length})
            </div>
            <div className="flex flex-wrap gap-1">
              {tags.removed.length > 0 ? tags.removed.map(tag => (
                <span key={`removed-${tag.id}-${tag.name}`} className="rounded-full bg-white px-2 py-0.5 text-[10px] text-red-700 border border-[#efd0d0]">#{tagLabel(tag)}</span>
              )) : <span className="text-[10px] text-[#829385]">无</span>}
            </div>
          </div>
        </div>
      </section>

      <section className="space-y-2">
        <div className="flex items-center justify-between text-xs font-bold text-ink">
          <span>正文 Markdown 行差异</span>
          <span className="text-[10px] font-normal text-[#819282]">LF 归一化</span>
        </div>
        <div className={`overflow-hidden rounded-lg border border-[#e1e9dc] bg-white ${compact ? 'max-h-72 overflow-y-auto' : 'max-h-[32rem] overflow-y-auto'}`}>
          {lineDiffs.length > 0 ? (
            lineDiffs.map((line, index) => <LineDiff key={`${line.kind}-${index}`} line={line} />)
          ) : (
            <div className="p-3 text-[11px] text-[#718573]">正文没有可展示的行级差异。</div>
          )}
        </div>
      </section>

      {!compact && (
        <div className="grid gap-3 sm:grid-cols-2">
          <div className="rounded-lg border border-[#e5ece2] bg-[#fafcf9] p-3">
            <div className="mb-1 flex items-center gap-1 text-[11px] font-semibold text-[#6f8172]"><ArrowUp className="h-3 w-3" />线上完整 Markdown</div>
            <pre className="max-h-48 overflow-auto whitespace-pre-wrap break-words text-[10px] leading-relaxed text-[#68796b]">{body.baselineMarkdown || '无线上基准'}</pre>
          </div>
          <div className="rounded-lg border border-[#d9eadb] bg-[#f7fbf7] p-3">
            <div className="mb-1 flex items-center gap-1 text-[11px] font-semibold text-forest-dark"><ArrowDown className="h-3 w-3" />Revision 完整 Markdown</div>
            <pre className="max-h-48 overflow-auto whitespace-pre-wrap break-words text-[10px] leading-relaxed text-[#425b48]">{body.revisionMarkdown || '无 Revision 正文'}</pre>
          </div>
        </div>
      )}
    </div>
  );
};
