import React, { memo, useDeferredValue, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArticleDiffPanel, StatusBadge, type AdminArticle, type ArticleDiff } from '../../../entities/article';
import type { ColumnItem } from '../../../entities/column';
import type { MediaItem } from '../../../entities/media';
import type { TagItem } from '../../../entities/tag';
import { MediaPickerModal } from '../../../features/pick-media';
import { ToastContainer, type ToastMessage } from '../../../shared/ui';
import type { ArticleEditorPermissions, MediaPickerTarget } from '../model/types';
import type { ArticleForm } from '../model/useArticleForm';
import {
  Save,
  Send,
  ArrowLeft,
  Image as ImageIcon,
  AlertTriangle,
  ChevronDown,
  Sparkles,
  Columns,
} from 'lucide-react';

interface ArticlePreviewProps {
  title: string;
  summary: string;
  bodyMarkdown: string;
}

interface MarkdownRuntime {
  parse: (markdown: string) => string;
  sanitize: (html: string) => string;
}

let markdownRuntimePromise: Promise<MarkdownRuntime> | undefined;
const loadMarkdownRuntime = () =>
  (markdownRuntimePromise ??= Promise.all([import('marked'), import('dompurify')]).then(([markedModule, purifyModule]) => ({
    parse: markdown => markedModule.marked.parse(markdown, { async: false }),
    sanitize: html => purifyModule.default.sanitize(html),
  })));

const ArticlePreview = memo(function ArticlePreview({ title, summary, bodyMarkdown }: ArticlePreviewProps) {
  const [bodyHtml, setBodyHtml] = useState('');

  useEffect(() => {
    if (!bodyMarkdown.trim()) return;
    let ignore = false;
    loadMarkdownRuntime().then(({ parse, sanitize }) => {
      if (!ignore) setBodyHtml(sanitize(parse(bodyMarkdown)));
    });
    return () => {
      ignore = true;
    };
  }, [bodyMarkdown]);

  return (
    <div className="bg-white rounded-2xl border border-[#e2ebd9] p-5 shadow-sm space-y-3">
      <div className="flex items-center justify-between border-b border-[#edf3ea] pb-2 text-xs font-semibold text-ink">
        <span>实时效果预览</span>
        <span className="text-[10px] text-[#869988] font-mono">Preview</span>
      </div>

      <div className="max-h-[600px] overflow-y-auto pr-1">
        <h1 className="font-serif font-bold text-xl text-ink mb-2">
          {title || '文章标题预览'}
        </h1>
        {summary && (
          <div className="p-3 bg-[#f2f6ee] rounded-lg text-xs italic text-[#3f5745] mb-3">
            {summary}
          </div>
        )}
        {bodyMarkdown.trim() ? (
          <div
            className="admin-markdown-preview text-xs leading-relaxed font-sans text-ink"
            dangerouslySetInnerHTML={{ __html: bodyHtml }}
          />
        ) : (
          <div className="text-xs text-[#8aa08e]">正文暂无内容...</div>
        )}
      </div>
    </div>
  );
});

interface ArticleEditorViewProps {
  siteCode: string;
  isNew: boolean;
  loading: boolean;
  saving: boolean;
  article: AdminArticle | null;
  columns: ColumnItem[];
  existingTags: TagItem[];
  form: ArticleForm;
  permissions: ArticleEditorPermissions;
  diffOpen: boolean;
  articleDiff: ArticleDiff | null;
  diffLoading: boolean;
  diffError: string | null;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onAddTag: (tagName: string) => void;
  onSelectMedia: (item: MediaItem, target: MediaPickerTarget) => void;
  onSaveDraft: () => void;
  onSubmitReview: () => void;
  onOpenDiff: () => void;
  onCloseDiff: () => void;
}

export const ArticleEditorView: React.FC<ArticleEditorViewProps> = ({
  siteCode,
  isNew,
  loading,
  saving,
  article,
  columns,
  existingTags,
  form,
  permissions,
  diffOpen,
  articleDiff,
  diffLoading,
  diffError,
  toasts,
  onDismissToast,
  onAddTag,
  onSelectMedia,
  onSaveDraft,
  onSubmitReview,
  onOpenDiff,
  onCloseDiff,
}) => {
  const {
    title,
    setTitle,
    slug,
    setSlug,
    summary,
    setSummary,
    bodyMarkdown,
    setBodyMarkdown,
    columnId,
    setColumnId,
    tags,
    newTagInput,
    setNewTagInput,
    coverMediaId,
    coverMediaUrl,
    accessPolicy,
    setAccessPolicy,
    expectedVersion,
    seoTitle,
    setSeoTitle,
    seoDesc,
    setSeoDesc,
    seoKeywords,
    setSeoKeywords,
  } = form;
  const { isAuthor, isPublishedArticle, isSlugImmutable, isEditable, canSubmitReview } = permissions;

  // SEO
  const [seoOpen, setSeoOpen] = useState(false);

  // 媒体选取弹窗控制
  const [mediaPickerOpen, setMediaPickerOpen] = useState(false);
  const [mediaPickerTarget, setMediaPickerTarget] = useState<MediaPickerTarget>('body');

  // 视图与全屏
  const [previewOpen, setPreviewOpen] = useState(true);
  const deferredTitle = useDeferredValue(title);
  const deferredSummary = useDeferredValue(summary);
  const deferredBody = useDeferredValue(bodyMarkdown);

  if (loading) {
    return <div className="py-20 text-center text-xs text-[#718573]">正在加载草稿数据...</div>;
  }

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      {/* 顶部操作条 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-4">
        <div className="flex items-center gap-3">
          <Link
            to="/articles"
            className="p-2 rounded-xl border border-[#d6e0d2] hover:bg-forest-soft text-[#617764] transition-colors"
          >
            <ArrowLeft className="w-4 h-4" />
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="font-serif font-bold text-xl sm:text-2xl text-ink">
                {isNew ? '撰写新文章草稿' : isPublishedArticle ? '编辑线上文章的下一版' : `编辑草稿: ${article?.title}`}
              </h1>
              {article && (
                <StatusBadge
                  publicationState={article.publicationState}
                  reviewState={article.reviewState}
                  publishAt={article.publishAt}
                  pendingPublishAt={article.pendingPublishAt}
                  pendingRevisionReviewState={article.pendingRevisionReviewState}
                  hasUnpublishedChanges={article.hasUnpublishedChanges}
                />
              )}
            </div>
            {article && (
              <p className="text-[11px] text-[#788e7b] mt-0.5 font-mono">
                ID: #{article.id} · 版本: v{expectedVersion} · 作者: {article.authorUsername}
              </p>
            )}
            {article?.hasUnpublishedChanges && (
              <div className="mt-2 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-[11px] text-amber-900">
                当前线上版本保持不变，正在编辑的是下一版 Revision
                {article.pendingPublishAt ? `，预约生效时间：${new Date(article.pendingPublishAt).toLocaleString()}` : ''}。
              </div>
            )}
          </div>
        </div>

        {/* 动作按钮 */}
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setPreviewOpen(!previewOpen)}
            className="hidden md:inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-[#d8e2d4] bg-white text-xs font-semibold hover:bg-forest-soft text-[#536b56]"
          >
            <Columns className="w-3.5 h-3.5" />
            <span>{previewOpen ? '隐藏预览' : '分栏预览'}</span>
          </button>

          {article && !isNew && (
            <button
              type="button"
              onClick={onOpenDiff}
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-[#d8e2d4] bg-white text-xs font-semibold hover:bg-forest-soft text-[#536b56]"
            >
              查看版本差异
            </button>
          )}
          {isAuthor && isEditable && (
            <>
              <button
                type="button"
                disabled={saving}
                onClick={onSaveDraft}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl border border-forest text-forest bg-white hover:bg-forest-light text-xs font-semibold shadow-sm transition-colors disabled:opacity-50"
              >
                <Save className="w-3.5 h-3.5" />
                <span>{saving ? '保存中...' : '保存草稿'}</span>
              </button>

              {canSubmitReview && (
                <button
                  type="button"
                  disabled={saving}
                  onClick={onSubmitReview}
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-forest hover:bg-forest-dark text-white text-xs font-semibold shadow transition-colors disabled:opacity-50"
                >
                  <Send className="w-3.5 h-3.5" />
                  <span>提交审核</span>
                </button>
              )}
            </>
          )}
        </div>
      </div>

      {article && !isNew && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="rounded-xl border border-[#e2e9df] bg-white p-4 shadow-sm">
            <div className="flex items-center justify-between text-xs font-bold text-ink">
              <span>当前线上版本 (PublishedVersion)</span>
              <span className="font-mono text-[#718573]">
                {article.publishedVersion ? `v${article.publishedVersion.version}` : '未上线'}
              </span>
            </div>
            <div className="mt-2 space-y-1 text-[11px] text-[#657968]">
              <div className="font-semibold text-ink line-clamp-2">
                {article.publishedVersion?.title || '当前没有对外可见内容'}
              </div>
              <div>线上状态：{article.publicationState === 'PUBLISHED' ? '已发布' : article.publicationState === 'WITHDRAWN' ? '已撤回' : '未上线'}</div>
              {article.publishedVersion?.lastModifiedBy && <div>最后修改人：{article.publishedVersion.lastModifiedBy}</div>}
            </div>
          </div>
          <div className="rounded-xl border border-[#d9eadb] bg-[#f7fbf7] p-4 shadow-sm">
            <div className="flex items-center justify-between text-xs font-bold text-forest-dark">
              <span>编辑中的下一版 (Active Revision)</span>
              <span className="font-mono">{article.activeRevision ? `v${article.activeRevision.version}` : '尚未创建'}</span>
            </div>
            <div className="mt-2 space-y-1 text-[11px] text-[#55705a]">
              <div className="font-semibold text-ink line-clamp-2">
                {article.activeRevision?.title || '保存后将从当前线上版本创建下一版'}
              </div>
              <div>审核状态：{article.activeRevision?.reviewState || '尚未创建'}</div>
              {article.activeRevision?.lastModifiedByUsername && <div>最后修改人：{article.activeRevision.lastModifiedByUsername}</div>}
              {article.pendingPublishAt && <div>预约生效：{new Date(article.pendingPublishAt).toLocaleString()}</div>}
            </div>
          </div>
        </div>
      )}

      {/* 提审检查警告展示 */}
      {article?.submissionWarnings && article.submissionWarnings.length > 0 && (
        <div className="p-4 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 flex items-start gap-2.5">
          <AlertTriangle className="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
          <div>
            <strong className="block font-semibold">提审就绪性提示（保存不受影响，提审前需处理）：</strong>
            <ul className="list-disc list-inside mt-1 space-y-0.5 text-[11px] text-amber-800">
              {article.submissionWarnings.map((w, i) => (
                <li key={i}>{w}</li>
              ))}
            </ul>
          </div>
        </div>
      )}

      {/* 主编辑表单与分栏编辑器 */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* 左侧主要内容区 */}
        <div className={`${previewOpen ? 'lg:col-span-7' : 'lg:col-span-12'} space-y-5`}>
          {/* 标题 */}
          <div>
            <label className="block text-xs font-semibold text-[#48614c] mb-1">
              文章标题 <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              required
              disabled={!isEditable}
              placeholder="请输入引人入胜的标题..."
              value={title}
              onChange={e => setTitle(e.target.value)}
              onBlur={form.autoSlug}
              className="w-full px-4 py-2.5 rounded-xl border border-[#d6e0d3] bg-white text-sm font-serif font-bold text-ink outline-none focus:border-forest"
            />
          </div>

          {/* 永久链接 Slug 与 访问策略 */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-[#48614c] mb-1">
                永久短链接标识 (Slug) <span className="text-red-500">*</span>
              </label>
              <input
                type="text"
                disabled={!isEditable || isSlugImmutable}
                placeholder="例如: spring-walk-notes"
                value={slug}
                onChange={e => setSlug(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] bg-white text-xs font-mono text-ink outline-none focus:border-forest"
              />
              <span className="text-[10px] text-[#869988] mt-1 block">
                {isSlugImmutable ? '文章首次发布后 Slug 固定，不可修改' : '只允许小写英文字母、数字和连字符，如: my-article-slug'}
              </span>
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#48614c] mb-1">
                可见性与访问策略
              </label>
              <select
                disabled={!isEditable}
                value={accessPolicy}
                onChange={e => setAccessPolicy(e.target.value as 'FREE' | 'SUBSCRIBED')}
                className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] bg-white text-xs font-semibold text-ink outline-none focus:border-forest"
              >
                <option value="FREE">免费开放阅读 (FREE)</option>
                <option value="SUBSCRIBED">需读者订阅授权 (SUBSCRIBED)</option>
              </select>
              <span className="text-[10px] text-[#869988] mt-1 block">
                设为需订阅时，未授权读者仅能阅读摘要导读
              </span>
            </div>
          </div>

          {/* 独立摘要 */}
          <div>
            <div className="flex items-center justify-between mb-1">
              <label className="text-xs font-semibold text-[#48614c]">
                文章自述摘要 (Summary)
              </label>
              <span className="text-[10px] text-[#859987] font-mono">
                {summary.length} / 500 字
              </span>
            </div>
            <textarea
              rows={3}
              disabled={!isEditable}
              placeholder="一段精炼的导语，独立于正文存在，在列表与受保护场景下对所有人可见..."
              value={summary}
              onChange={e => setSummary(e.target.value)}
              className="w-full px-3.5 py-2 rounded-xl border border-[#d6e0d3] bg-white text-xs text-ink outline-none focus:border-forest"
            />
          </div>

          {/* 栏目与标签 */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-[#48614c] mb-1">
                所属栏目 <span className="text-red-500">*</span>
              </label>
              <select
                disabled={!isEditable}
                value={columnId || ''}
                onChange={e => setColumnId(e.target.value ? parseInt(e.target.value, 10) : undefined)}
                className="w-full px-3 py-2 rounded-xl border border-[#d6e0d3] bg-white text-xs font-medium text-ink outline-none focus:border-forest"
              >
                <option value="">-- 请选择所属栏目 --</option>
                {columns.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.parentCode ? `↳ ${c.name} (${c.code})` : `${c.name} (${c.code})`}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#48614c] mb-1">
                文章标签 ({tags.length}/10)
              </label>
              <div className="flex items-center gap-1.5">
                <input
                  type="text"
                  disabled={!isEditable}
                  placeholder="输入标签名按回车挂载..."
                  value={newTagInput}
                  onChange={e => setNewTagInput(e.target.value)}
                  onKeyDown={e => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      onAddTag(newTagInput);
                    }
                  }}
                  className="flex-1 px-3 py-2 rounded-xl border border-[#d6e0d3] bg-white text-xs outline-none focus:border-forest"
                />
                <button
                  type="button"
                  disabled={!isEditable || !newTagInput.trim()}
                  onClick={() => onAddTag(newTagInput)}
                  className="px-3 py-2 rounded-xl bg-forest-soft hover:bg-forest-light text-forest text-xs font-semibold"
                >
                  添加
                </button>
              </div>

              {/* 现有标签快捷挂载 */}
              <div className="flex items-center gap-1.5 flex-wrap mt-2">
                {tags.map(t => (
                  <span
                    key={t}
                    className="inline-flex items-center gap-1 bg-forest text-white text-[11px] px-2.5 py-0.5 rounded-full"
                  >
                    <span>#{t}</span>
                    {isEditable && (
                      <button type="button" onClick={() => form.removeTag(t)} className="hover:text-red-200">
                        ×
                      </button>
                    )}
                  </span>
                ))}
              </div>

              {/* 站点已有标签快捷选择 */}
              {existingTags.length > 0 && isEditable && (
                <div className="flex items-center gap-1.5 flex-wrap mt-2 text-[11px] text-[#718573]">
                  <span>常用标签:</span>
                  {existingTags
                    .filter(et => et.active && !tags.includes(et.name))
                    .slice(0, 8)
                    .map(et => (
                      <button
                        key={et.id}
                        type="button"
                        onClick={() => onAddTag(et.name)}
                        className="px-1.5 py-0.5 bg-[#f0f4ec] hover:bg-[#e2ebd9] text-[#4d6950] rounded transition-colors"
                      >
                        +{et.name}
                      </button>
                    ))}
                </div>
              )}
            </div>
          </div>

          {/* 正文 Markdown 编辑器 */}
          <div className="space-y-2">
            <div className="flex items-center justify-between border-b border-[#e5ebe0] pb-2">
              <label className="text-xs font-semibold text-[#48614c]">
                正文内容 (Markdown 格式)
              </label>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  disabled={!isEditable}
                  onClick={() => {
                    setMediaPickerTarget('body');
                    setMediaPickerOpen(true);
                  }}
                  className="inline-flex items-center gap-1 text-xs text-forest hover:bg-forest-soft px-2.5 py-1 rounded-lg border border-[#d6e0d3] font-semibold"
                >
                  <ImageIcon className="w-3.5 h-3.5" />
                  <span>插入媒体素材</span>
                </button>
              </div>
            </div>

            <textarea
              rows={18}
              disabled={!isEditable}
              value={bodyMarkdown}
              onChange={e => setBodyMarkdown(e.target.value)}
              placeholder="# 输入 Markdown 标题与正文...&#10;&#10;支持标题、段落、列表、代码块、表格以及媒体占位符 ![alt](media://{id}) 与 :::video{id}:::"
              className="w-full p-4 rounded-xl border border-[#d6e0d3] bg-white text-xs sm:text-sm font-mono text-ink leading-relaxed outline-none focus:border-forest resize-y"
            />
          </div>

          {/* SEO 折叠面板 */}
          <div className="rounded-xl border border-[#e2ebd9] bg-white overflow-hidden">
            <button
              type="button"
              onClick={() => setSeoOpen(!seoOpen)}
              className="w-full p-3.5 text-xs font-semibold text-ink flex items-center justify-between hover:bg-[#f8faf6]"
            >
              <span className="flex items-center gap-2">
                <Sparkles className="w-4 h-4 text-forest" />
                <span>搜索引擎优化 (SEO 设置)</span>
              </span>
              <ChevronDown className={`w-4 h-4 text-[#8ea090] transition-transform ${seoOpen ? 'rotate-180' : ''}`} />
            </button>

            {seoOpen && (
              <div className="p-4 pt-1 border-t border-[#edf2ea] space-y-3 text-xs bg-[#fafbf9]">
                <div>
                  <label className="block text-[11px] font-semibold text-[#5a715e] mb-1">SEO 标题 (留空兜底为: 标题 | 站名)</label>
                  <input
                    type="text"
                    disabled={!isEditable}
                    value={seoTitle}
                    onChange={e => setSeoTitle(e.target.value)}
                    className="w-full px-3 py-1.5 rounded-lg border border-[#d8e2d4] bg-white text-xs outline-none"
                    placeholder="留空自动遵循全局规则"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-semibold text-[#5a715e] mb-1">SEO 描述 (留空兜底为摘要前160字)</label>
                  <input
                    type="text"
                    disabled={!isEditable}
                    value={seoDesc}
                    onChange={e => setSeoDesc(e.target.value)}
                    className="w-full px-3 py-1.5 rounded-lg border border-[#d8e2d4] bg-white text-xs outline-none"
                    placeholder="留空自动遵循全局规则"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-semibold text-[#5a715e] mb-1">SEO 关键词 (逗号分隔，最多10个)</label>
                  <input
                    type="text"
                    disabled={!isEditable}
                    value={seoKeywords}
                    onChange={e => setSeoKeywords(e.target.value)}
                    className="w-full px-3 py-1.5 rounded-lg border border-[#d8e2d4] bg-white text-xs outline-none"
                    placeholder="例如: 园艺, 花园, 慢生活"
                  />
                </div>
              </div>
            )}
          </div>
        </div>

        {/* 右侧实时预览区 */}
        {previewOpen && (
          <div className="lg:col-span-5 space-y-5">
            {/* 封面图卡片 */}
            <div className="bg-white rounded-2xl border border-[#e2ebd9] p-4 shadow-sm space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-ink">代表封面图 (Cover)</span>
                {isEditable && (
                  <button
                    type="button"
                    onClick={() => {
                      setMediaPickerTarget('cover');
                      setMediaPickerOpen(true);
                    }}
                    className="text-xs text-forest hover:underline font-semibold"
                  >
                    {coverMediaId ? '更换封面' : '+ 选择封面'}
                  </button>
                )}
              </div>

              {coverMediaUrl ? (
                <div className="relative aspect-[16/10] rounded-xl overflow-hidden bg-forest-soft">
                  <img src={coverMediaUrl} alt="封面图" className="w-full h-full object-cover" />
                  {isEditable && (
                    <button
                      type="button"
                      onClick={form.clearCover}
                      className="absolute top-2 right-2 bg-black/60 text-white text-[10px] px-2 py-0.5 rounded"
                    >
                      移除封面
                    </button>
                  )}
                </div>
              ) : (
                <div className="p-6 text-center border-2 border-dashed border-[#dce5d8] rounded-xl text-xs text-[#8aa08e]">
                  未指定封面图（列表页将自动降级展示无图排版）
                </div>
              )}
            </div>

            {/* Markdown 渲染预览 */}
            <ArticlePreview title={deferredTitle} summary={deferredSummary} bodyMarkdown={deferredBody} />
          </div>
        )}
      </div>

      {/* 差异查看弹窗 */}
      {diffOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm">
          <div className="flex max-h-[90vh] w-full max-w-5xl flex-col overflow-hidden rounded-2xl border border-[#dce5d8] bg-white shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#e5ebe0] bg-[#f8faf6] p-5">
              <div>
                <div className="text-[10px] font-bold uppercase tracking-wider text-terracotta">Version Diff / 版本差异</div>
                <h2 className="mt-1 font-serif text-lg font-bold text-ink">{article?.title || '文章版本差异'}</h2>
              </div>
              <button
                type="button"
                onClick={onCloseDiff}
                className="rounded-lg p-1.5 text-[#718573] hover:bg-forest-soft"
                aria-label="关闭版本差异"
              >
                ×
              </button>
            </div>
            <div className="flex-1 overflow-y-auto p-5">
              <ArticleDiffPanel diff={articleDiff} loading={diffLoading} error={diffError} />
            </div>
          </div>
        </div>
      )}

      {/* 媒体选择弹窗 */}
      <MediaPickerModal
        siteCode={siteCode}
        isOpen={mediaPickerOpen}
        onClose={() => setMediaPickerOpen(false)}
        onSelect={item => onSelectMedia(item, mediaPickerTarget)}
        filterType={mediaPickerTarget === 'cover' ? 'IMAGE' : undefined}
      />
    </div>
  );
};
