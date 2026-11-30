import React, { memo, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArticleBodyHtml,
  ArticleDiffPanel,
  StatusBadge,
  usePreviewArticleBodyMutation,
  type AdminArticle,
  type ArticleDiff,
} from '../../../entities/article';
import type { ColumnItem } from '../../../entities/column';
import type { MediaItem } from '../../../entities/media';
import type { TagItem } from '../../../entities/tag';
import { MediaPickerModal } from '../../../features/pick-media';
import { WechatArticlePanel } from '../../../features/wechat-article';
import { formatDateTime } from '../../../shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '../../../shared/ui';
import type { ArticleEditorPermissions, MediaPickerTarget } from '../model/types';
import type { ArticleForm } from '../model/useArticleDraftWorkspace';
import {
  AlertTriangle,
  ArrowLeft,
  ChevronDown,
  GitCompare,
  Image as ImageIcon,
  Plus,
  Save,
  Send,
  X,
} from 'lucide-react';

interface ArticlePreviewProps {
  siteCode: string;
  title: string;
  summary: string;
  bodyMarkdown: string;
}

const REVIEW_STATE_LABELS: Record<string, string> = {
  DRAFT: '草稿',
  IN_REVIEW: '待审核',
  REJECTED: '已打回',
  APPROVED: '审核通过',
};

const PUBLICATION_STATE_LABELS: Record<string, string> = {
  PUBLISHED: '已发布',
  WITHDRAWN: '已撤回',
  NOT_PUBLISHED: '未上线',
};

const ArticlePreview = memo(function ArticlePreview({ siteCode, title, summary, bodyMarkdown }: ArticlePreviewProps) {
  const [previewBody, { data, isLoading, isError }] = usePreviewArticleBodyMutation();

  useEffect(() => {
    if (!bodyMarkdown.trim()) return;
    const request = previewBody({ siteCode, bodyMarkdown });
    return () => request.abort();
  }, [bodyMarkdown, previewBody, siteCode]);

  return (
    <div className={ui.card}>
      {isError && (
        <div className="px-[var(--spacing-20)] pt-[var(--spacing-8)] text-sm text-danger" role="alert">
          预览失败。
          <button
            type="button"
            onClick={() => void previewBody({ siteCode, bodyMarkdown })}
            className={`${ui.btnSecondary} ${ui.sm}`}
          >
            重试
          </button>
        </div>
      )}
      {isLoading && <div className="px-[var(--spacing-20)] pt-[var(--spacing-8)] text-sm text-fg-3" role="status">渲染中…</div>}

      <div className="max-h-[600px] overflow-y-auto px-[var(--spacing-20)] py-[var(--spacing-16)]">
        <h1 className="mb-[var(--spacing-12)] font-serif text-xl font-semibold text-fg">{title || '文章标题预览'}</h1>
        {summary && <div className="mb-[var(--spacing-16)] rounded-lg bg-raised px-[var(--spacing-12)] py-[var(--spacing-8)] text-sm text-fg-2">{summary}</div>}
        {bodyMarkdown.trim() ? (
          <ArticleBodyHtml
            className="admin-markdown-preview text-sm leading-relaxed font-sans text-fg"
            sanitizedHtml={data?.html ?? ''}
          />
        ) : (
          <div className="text-sm text-fg-3">正文暂无内容</div>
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

const Required = () => <span className="text-danger">*</span>;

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

  // 预览弹窗
  const [previewModalOpen, setPreviewModalOpen] = useState(false);
  const previewDialogRef = useRef<HTMLDialogElement>(null);

  if (loading) {
    return <div className={ui.empty}>正在加载草稿</div>;
  }

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      {/* 顶部操作条 */}
      <div>
        <Link to="/articles" className={`${ui.btnGhost} ${ui.sm} -ml-[var(--spacing-12)] mb-[var(--spacing-8)]`}>
          <ArrowLeft className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
          <span>文章列表</span>
        </Link>
        <PageHeader
          title={isNew ? '撰写新草稿' : isPublishedArticle ? '编辑线上文章的下一版' : `编辑草稿：${article?.title}`}
          description={
            article && (
              <span className="flex flex-wrap items-center gap-x-[var(--spacing-12)] gap-y-[var(--spacing-4)]">
                <StatusBadge
                  publicationState={article.publicationState}
                  reviewState={article.reviewState}
                  publishAt={article.publishAt}
                  pendingPublishAt={article.pendingPublishAt}
                  pendingRevisionReviewState={article.pendingRevisionReviewState}
                  hasUnpublishedChanges={article.hasUnpublishedChanges}
                />
                <span className={ui.mono}>
                  #{article.id} · v{expectedVersion} · {article.authorUsername}
                </span>
              </span>
            )
          }
          actions={
            <>
              <button
                type="button"
                className={ui.btnSecondary}
                aria-haspopup="dialog"
                onClick={() => {
                  previewDialogRef.current?.showModal();
                  setPreviewModalOpen(true);
                }}
              >
                预览
              </button>
              {article && !isNew && (
                <button type="button" onClick={onOpenDiff} className={ui.btnSecondary}>
                  <GitCompare className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                  <span>查看版本差异</span>
                </button>
              )}
              {isAuthor && isEditable && (
                <>
                  <button
                    type="button"
                    disabled={saving}
                    onClick={onSaveDraft}
                    className={canSubmitReview ? ui.btnSecondary : ui.btnPrimary}
                  >
                    <Save className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                    <span>{saving ? '保存中' : '保存草稿'}</span>
                  </button>

                  {canSubmitReview && (
                    <button type="button" disabled={saving} onClick={onSubmitReview} className={ui.btnPrimary}>
                      <Send className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                      <span>提交审核</span>
                    </button>
                  )}
                </>
              )}
            </>
          }
        />
        {article?.hasUnpublishedChanges && (
          <div className={ui.noticeWarning}>
            <span>
              当前线上版本保持不变，正在编辑的是下一版修订
              {article.pendingPublishAt && (
                <span className="tabular-nums">，预约生效时间 {formatDateTime(article.pendingPublishAt)}</span>
              )}
            </span>
          </div>
        )}
      </div>

      {article && !isNew && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-[var(--spacing-16)]">
          <div className={`${ui.card} px-[var(--spacing-20)] py-[var(--spacing-16)]`}>
            <div className="flex items-center justify-between gap-[var(--spacing-16)]">
              <h2 className="text-sm font-medium text-fg">当前线上版本</h2>
              <span className={ui.mono}>
                {article.publishedVersion
                  ? `v${article.publishedVersion.version}`
                  : article.publicationState === 'PUBLISHED'
                    ? '线上'
                    : '未上线'}
              </span>
            </div>
            <div className="mt-[var(--spacing-8)] space-y-[var(--spacing-4)] text-meta text-fg-3">
              <div className="text-sm text-fg line-clamp-2">
                {article.publishedVersion?.title ||
                  (article.publicationState === 'PUBLISHED'
                    ? '当前线上 Article 仍保持上一版内容；在“查看版本差异”中比较详细快照'
                    : '当前没有对外可见内容')}
              </div>
              <div>线上状态：{PUBLICATION_STATE_LABELS[article.publicationState] ?? '未上线'}</div>
              {article.publishedVersion?.lastModifiedBy && <div>最后修改人：{article.publishedVersion.lastModifiedBy}</div>}
            </div>
          </div>
          <div className={`${ui.card} px-[var(--spacing-20)] py-[var(--spacing-16)]`}>
            <div className="flex items-center justify-between gap-[var(--spacing-16)]">
              <h2 className="text-sm font-medium text-fg">编辑中的下一版</h2>
              <span className={ui.mono}>{article.activeRevision ? `v${article.activeRevision.version}` : '尚未创建'}</span>
            </div>
            <div className="mt-[var(--spacing-8)] space-y-[var(--spacing-4)] text-meta text-fg-3">
              <div className="text-sm text-fg line-clamp-2">
                {article.activeRevision?.title || '保存后将从当前线上版本创建下一版'}
              </div>
              <div>
                审核状态：
                {article.activeRevision?.reviewState
                  ? REVIEW_STATE_LABELS[article.activeRevision.reviewState] ?? article.activeRevision.reviewState
                  : '尚未创建'}
              </div>
              {article.activeRevision?.lastModifiedByUsername && <div>最后修改人：{article.activeRevision.lastModifiedByUsername}</div>}
              {article.pendingPublishAt && (
                <div className="tabular-nums">预约生效：{formatDateTime(article.pendingPublishAt)}</div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* 提审检查警告展示 */}
      {article?.submissionWarnings && article.submissionWarnings.length > 0 && (
        <div className={ui.noticeWarning}>
          <AlertTriangle className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 mt-[var(--spacing-2)]" strokeWidth={1.5} />
          <div>
            <div className="font-medium">提审前需处理以下问题（不影响保存）</div>
            <ul className="list-disc list-inside mt-[var(--spacing-4)] space-y-[var(--spacing-2)]">
              {article.submissionWarnings.map((w, i) => (
                <li key={i}>{w}</li>
              ))}
            </ul>
          </div>
        </div>
      )}

      {/* 主编辑表单 */}
      <div className="grid gap-[var(--spacing-24)]">
        <div className="space-y-[var(--spacing-24)]">
          {/* 标题 */}
          <div>
            <label className={ui.label}>
              标题 <Required />
            </label>
            <input
              type="text"
              required
              disabled={!isEditable}
              placeholder="文章标题"
              value={title}
              onChange={e => setTitle(e.target.value)}
              onBlur={form.autoSlug}
              className={`${ui.input} h-[var(--spacing-40)] font-serif text-base font-semibold`}
            />
          </div>

          {/* 永久链接 Slug 与 访问策略 */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-[var(--spacing-16)]">
            <div>
              <label className={ui.label}>
                短链 <Required />
              </label>
              <input
                type="text"
                disabled={!isEditable || isSlugImmutable}
                placeholder="spring-walk-notes"
                value={slug}
                onChange={e => setSlug(e.target.value)}
                className={`${ui.input} font-mono`}
              />
              <p className={`${ui.hint} mt-[var(--spacing-6)]`}>
                {isSlugImmutable ? '首次发布后短链固定，不可修改' : '仅限小写英文字母、数字和连字符'}
              </p>
            </div>

            <div>
              <label className={ui.label}>访问策略</label>
              <select
                disabled={!isEditable}
                value={accessPolicy}
                onChange={e => setAccessPolicy(e.target.value as 'FREE' | 'SUBSCRIBED')}
                className={ui.input}
              >
                <option value="FREE">免费阅读</option>
                <option value="SUBSCRIBED">订阅后阅读</option>
              </select>
              <p className={`${ui.hint} mt-[var(--spacing-6)]`}>设为订阅后阅读时，未授权读者仅能阅读摘要</p>
            </div>
          </div>

          {/* 独立摘要 */}
          <div>
            <div className="flex items-center justify-between">
              <label className={ui.label}>摘要</label>
              <span className={`${ui.mono} mb-[var(--spacing-6)]`}>{summary.length} / 500</span>
            </div>
            <textarea
              rows={3}
              disabled={!isEditable}
              placeholder="一段简短导语"
              value={summary}
              onChange={e => setSummary(e.target.value)}
              className={ui.textarea}
            />
            <p className={`${ui.hint} mt-[var(--spacing-6)]`}>独立于正文，在列表与受保护场景下对所有人可见</p>
          </div>

          {/* 栏目与标签 */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-[var(--spacing-16)]">
            <div>
              <label className={ui.label}>
                栏目 <Required />
              </label>
              <select
                disabled={!isEditable}
                value={columnId || ''}
                onChange={e => setColumnId(e.target.value ? parseInt(e.target.value, 10) : undefined)}
                className={ui.input}
              >
                <option value="">选择栏目</option>
                {columns.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.parentCode ? `　${c.name} (${c.code})` : `${c.name} (${c.code})`}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className={ui.label}>
                标签 <span className="font-normal text-fg-3 tabular-nums">{tags.length}/{form.maxTags}</span>
              </label>
              <div className="flex items-center gap-[var(--spacing-8)]">
                <input
                  type="text"
                  disabled={!isEditable}
                  placeholder="输入标签后回车"
                  value={newTagInput}
                  onChange={e => setNewTagInput(e.target.value)}
                  onKeyDown={e => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      onAddTag(newTagInput);
                    }
                  }}
                  className={`${ui.input} flex-1`}
                />
                <button
                  type="button"
                  disabled={!isEditable || !newTagInput.trim()}
                  onClick={() => onAddTag(newTagInput)}
                  className={ui.btnSecondary}
                >
                  添加
                </button>
              </div>

              {/* 现有标签快捷挂载 */}
              {tags.length > 0 && (
                <div className="flex items-center gap-[var(--spacing-4)] flex-wrap mt-[var(--spacing-8)]">
                  {tags.map(t => (
                    <span key={t} className={`${ui.tag} gap-[var(--spacing-4)] bg-forest-soft! text-forest!`}>
                      <span>#{t}</span>
                      {isEditable && (
                        <button
                          type="button"
                          onClick={() => form.removeTag(t)}
                          className="-mr-[var(--spacing-4)] rounded text-forest/70 transition-colors duration-150 hover:text-forest"
                          aria-label={`移除标签 ${t}`}
                        >
                          <X className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                        </button>
                      )}
                    </span>
                  ))}
                </div>
              )}

              {/* 站点已有标签快捷选择 */}
              {existingTags.length > 0 && isEditable && (
                <div className="flex items-center gap-[var(--spacing-4)] flex-wrap mt-[var(--spacing-8)]">
                  <span className={`${ui.hint} mr-[var(--spacing-4)]`}>常用标签</span>
                  {existingTags
                    .filter(et => et.active && !tags.includes(et.name))
                    .slice(0, 8)
                    .map(et => (
                      <button
                        key={et.id}
                        type="button"
                        onClick={() => onAddTag(et.name)}
                        className={`${ui.tag} gap-[var(--spacing-4)] transition-colors duration-150 hover:bg-sunken hover:text-fg`}
                      >
                        <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                        <span>{et.name}</span>
                      </button>
                    ))}
                </div>
              )}
            </div>
          </div>

          {/* 正文 Markdown 编辑器 */}
          <div>
            <div className="flex items-center justify-between mb-[var(--spacing-6)]">
              <label className={`${ui.label} mb-0!`}>正文（Markdown）</label>
              <button
                type="button"
                disabled={!isEditable}
                onClick={() => {
                  setMediaPickerTarget('body');
                  setMediaPickerOpen(true);
                }}
                className={`${ui.btnGhost} ${ui.sm}`}
              >
                <ImageIcon className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                <span>插入媒体素材</span>
              </button>
            </div>

            <textarea
              rows={18}
              disabled={!isEditable}
              value={bodyMarkdown}
              onChange={e => setBodyMarkdown(e.target.value)}
              placeholder="使用 Markdown 撰写正文"
              className={`${ui.textarea} font-mono resize-y`}
            />
            <p className={`${ui.hint} mt-[var(--spacing-6)]`}>
              支持标题、段落、列表、代码块、表格，以及媒体占位符 <code className="font-mono">![alt](media://{'{id}'})</code> 与{' '}
              <code className="font-mono">:::video{'{id}'}:::</code>
            </p>
          </div>

          {/* SEO 折叠面板 */}
          <div className={`${ui.card} overflow-hidden`}>
            <button
              type="button"
              onClick={() => setSeoOpen(!seoOpen)}
              aria-expanded={seoOpen}
              className="w-full px-[var(--spacing-20)] py-[var(--spacing-16)] flex items-center justify-between text-sm font-medium text-fg transition-colors duration-150 hover:bg-raised/60"
            >
              <span>SEO 设置</span>
              <ChevronDown
                className={`w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3 transition-transform duration-150 ${seoOpen ? 'rotate-180' : ''}`}
                strokeWidth={1.5}
              />
            </button>

            {seoOpen && (
              <div className="px-[var(--spacing-20)] py-[var(--spacing-16)] border-t border-line space-y-[var(--spacing-16)]">
                <div>
                  <label className={ui.label}>SEO 标题</label>
                  <input
                    type="text"
                    disabled={!isEditable}
                    value={seoTitle}
                    onChange={e => setSeoTitle(e.target.value)}
                    className={ui.input}
                    placeholder="留空则遵循全局规则"
                  />
                  <p className={`${ui.hint} mt-[var(--spacing-6)]`}>留空时使用「标题 | 站名」</p>
                </div>
                <div>
                  <label className={ui.label}>SEO 描述</label>
                  <input
                    type="text"
                    disabled={!isEditable}
                    value={seoDesc}
                    onChange={e => setSeoDesc(e.target.value)}
                    className={ui.input}
                    placeholder="留空则遵循全局规则"
                  />
                  <p className={`${ui.hint} mt-[var(--spacing-6)]`}>留空时使用摘要前 160 字</p>
                </div>
                <div>
                  <label className={ui.label}>SEO 关键词</label>
                  <input
                    type="text"
                    disabled={!isEditable}
                    value={seoKeywords}
                    onChange={e => setSeoKeywords(e.target.value)}
                    className={ui.input}
                    placeholder="园艺, 花园, 慢生活"
                  />
                  <p className={`${ui.hint} mt-[var(--spacing-6)]`}>逗号分隔，最多 10 个</p>
                </div>
              </div>
            )}
          </div>
        </div>

        {/* 封面图卡片 */}
        <div className={ui.card}>
          <div className={ui.cardHeader}>
            <h2 className={ui.cardTitle}>封面图</h2>
            {isEditable && (
              <button
                type="button"
                onClick={() => {
                  setMediaPickerTarget('cover');
                  setMediaPickerOpen(true);
                }}
                className={`${ui.btnGhost} ${ui.sm}`}
              >
                {coverMediaId ? '更换封面' : '选择封面'}
              </button>
            )}
          </div>

          <div className="px-[var(--spacing-20)] py-[var(--spacing-16)]">
            {coverMediaUrl ? (
              <div className="relative aspect-[16/10] rounded-lg overflow-hidden bg-raised">
                <img src={coverMediaUrl} alt="封面图" className="w-full h-full object-cover" />
                {isEditable && (
                  <button
                    type="button"
                    onClick={form.clearCover}
                    className="absolute top-[var(--spacing-8)] right-[var(--spacing-8)] inline-flex items-center h-[var(--spacing-24)] px-[var(--spacing-8)] rounded-md bg-fg/70 text-xs text-surface transition-colors duration-150 hover:bg-fg/85"
                  >
                    移除封面
                  </button>
                )}
              </div>
            ) : (
              <div className="rounded-lg bg-raised px-[var(--spacing-16)] py-[var(--spacing-24)] text-center text-meta text-fg-3">
                未设置封面，列表页将以无图样式展示
              </div>
            )}
          </div>
        </div>
      </div>

      {article && !isNew && (
        <WechatArticlePanel articleId={article.id} version={expectedVersion} />
      )}

      <dialog
        ref={previewDialogRef}
        onClose={() => setPreviewModalOpen(false)}
        aria-labelledby="article-preview-title"
        className={`${ui.dialog} m-auto max-h-[90vh] w-[calc(100%-2rem)] max-w-3xl overflow-y-auto backdrop:bg-black/50`}
      >
        <div className={ui.cardHeader}>
          <h2 id="article-preview-title" className={ui.cardTitle}>文章预览</h2>
          <form method="dialog">
            <button type="submit" className={`${ui.btnSecondary} ${ui.sm}`}>关闭</button>
          </form>
        </div>
        {previewModalOpen && (
          <ArticlePreview siteCode={siteCode} title={title} summary={summary} bodyMarkdown={bodyMarkdown} />
        )}
      </dialog>

      {/* 差异查看弹窗 */}
      {diffOpen && (
        <div className={ui.overlay}>
          <div className={`${ui.dialog} flex max-h-[90vh] max-w-5xl! flex-col overflow-hidden`}>
            <div className={ui.cardHeader}>
              <h2 className="font-serif text-lg font-semibold text-fg truncate">{article?.title || '文章版本差异'}</h2>
              <button
                type="button"
                onClick={onCloseDiff}
                className={`${ui.btnGhost} ${ui.icon} shrink-0`}
                aria-label="关闭版本差异"
              >
                <X className="w-[18px] h-[18px]" strokeWidth={1.5} />
              </button>
            </div>
            <div className="flex-1 overflow-y-auto p-[var(--spacing-20)]">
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
