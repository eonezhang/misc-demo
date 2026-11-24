import React, { useDeferredValue, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { StatusBadge, type AdminArticle } from '@/entities/article';
import type { PageResponse } from '@/shared/api';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import type { ArticlePermissions, ArticleTab } from '../model/types';
import {
  AlertTriangle,
  CalendarOff,
  ChevronLeft,
  ChevronRight,
  PenLine,
  Plus,
  RotateCcw,
  Search,
  Send,
  Trash2,
} from 'lucide-react';

interface ArticlesViewProps {
  data: PageResponse<AdminArticle> | null;
  loading: boolean;
  activeTab: ArticleTab;
  page: number;
  currentStaffId: number | null;
  permissions: ArticlePermissions;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onTabChange: (tab: ArticleTab) => void;
  onPageChange: (page: number) => void;
  onCreateArticle: () => void;
  onSubmitForReview: (article: AdminArticle) => void;
  onWithdrawSubmission: (article: AdminArticle) => void;
  onWithdrawArticle: (article: AdminArticle) => void;
  onVoidSchedule: (article: AdminArticle) => void;
  onDeleteArticle: (article: AdminArticle) => void;
}

const TABS: { key: ArticleTab; label: string }[] = [
  { key: 'DRAFT', label: '草稿箱' },
  { key: 'IN_REVIEW', label: '待审核' },
  { key: 'REJECTED', label: '被打回' },
  { key: 'APPROVED', label: '已通过 / 线上' },
];

const rowAction = `${ui.btnGhost} ${ui.sm}`;
const rowDangerAction = `${ui.btnDangerGhost} ${ui.sm}`;

export const ArticlesView: React.FC<ArticlesViewProps> = ({
  data,
  loading,
  activeTab,
  page,
  currentStaffId,
  permissions,
  toasts,
  onDismissToast,
  onTabChange,
  onPageChange,
  onCreateArticle,
  onSubmitForReview,
  onWithdrawSubmission,
  onWithdrawArticle,
  onVoidSchedule,
  onDeleteArticle,
}) => {
  const [searchParams] = useSearchParams();
  const [searchQuery, setSearchQuery] = useState(() => searchParams.get('search') ?? '');
  const [sortBy, setSortBy] = useState<'new' | 'title' | 'author'>('new');
  const deferredQuery = useDeferredValue(searchQuery.trim().toLocaleLowerCase('zh-CN'));
  const visibleItems = useMemo(() => {
    const items = data?.items ?? [];
    const filtered = deferredQuery
      ? items.filter(article => [article.title, article.slug, article.authorUsername, article.columnName]
          .some(value => value?.toLocaleLowerCase('zh-CN').includes(deferredQuery)))
      : [...items];
    if (sortBy === 'title') return filtered.sort((a, b) => a.title.localeCompare(b.title, 'zh-CN'));
    if (sortBy === 'author') return filtered.sort((a, b) => a.authorUsername.localeCompare(b.authorUsername, 'zh-CN'));
    return filtered.sort((a, b) => b.updatedAt.localeCompare(a.updatedAt));
  }, [data, deferredQuery, sortBy]);

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <div>
        <p className="mb-[var(--spacing-6)] text-xs font-bold text-accent">内容管理</p>
        <PageHeader
        title="文章管理"
        description="发布、编辑与整理全部内容，并跟踪稿件的审核与发布生命周期"
        actions={
          permissions.canCreate && (
            <button type="button" onClick={onCreateArticle} className={ui.btnPrimary}>
              <PenLine className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>新建草稿</span>
            </button>
          )
          }
        />
      </div>

      {/* 列表数据表格 */}
      <div className={`${ui.card} overflow-hidden`}>
        <div className="flex flex-col gap-[var(--spacing-12)] border-b border-border-subtle p-[var(--spacing-16)] xl:flex-row xl:items-center xl:justify-between">
          <div role="tablist" className="grid min-w-0 grid-cols-2 gap-[var(--spacing-6)] sm:flex sm:overflow-x-auto">
            {TABS.map(tab => {
              const active = activeTab === tab.key;
              return (
                <button
                  key={tab.key}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => onTabChange(tab.key)}
                  className={`inline-flex min-h-[var(--spacing-34)] w-full items-center justify-center rounded-pill border px-[var(--spacing-8)] text-sm whitespace-nowrap transition-colors sm:w-auto sm:px-[var(--spacing-12)] ${
                    active ? 'border-accent bg-accent-subtle font-semibold text-accent' : 'border-border-subtle bg-surface text-ink-secondary hover:border-border-strong hover:text-ink'
                  }`}
                >
                  {tab.label}
                  {active && <span className="ml-[var(--spacing-6)] grid h-[var(--spacing-18)] min-w-[var(--spacing-18)] place-items-center rounded-pill bg-surface px-[var(--spacing-4)] text-2xs tabular-nums">{data?.total ?? 0}</span>}
                </button>
              );
            })}
          </div>
          <div className="flex flex-wrap items-center gap-[var(--spacing-10)]">
            <label className="relative min-w-[calc(var(--spacing)*200)] flex-1 sm:flex-none">
              <Search className="pointer-events-none absolute left-[var(--spacing-12)] top-1/2 size-[var(--icon-size-xs)] -translate-y-1/2 text-ink-tertiary" strokeWidth={1.8} aria-hidden="true" />
              <input type="search" value={searchQuery} onChange={event => setSearchQuery(event.target.value)} placeholder="搜索标题、栏目或作者…" aria-label="搜索文章" className={`${ui.input} h-[var(--spacing-38)] pl-[var(--spacing-40)]`} />
            </label>
            <label className="flex items-center gap-[var(--spacing-8)] text-xs text-ink-tertiary">
              排序
              <select value={sortBy} onChange={event => setSortBy(event.target.value as typeof sortBy)} className={`${ui.input} h-[var(--spacing-38)] w-auto! cursor-pointer`}>
                <option value="new">最新更新</option>
                <option value="title">标题</option>
                <option value="author">作者</option>
              </select>
            </label>
          </div>
        </div>
        {loading ? (
          <div className={ui.empty}>正在加载文章</div>
        ) : !data || visibleItems.length === 0 ? (
          <div className={`${ui.empty} space-y-[var(--spacing-12)]`}>
            <p>{deferredQuery ? '没有匹配当前页的文章' : '该分类下暂无文章'}</p>
            {activeTab === 'DRAFT' && permissions.canCreate && (
              <button type="button" onClick={onCreateArticle} className={`${ui.btnSecondary} ${ui.sm}`}>
                <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                <span>创建第一篇草稿</span>
              </button>
            )}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="article-admin-table w-full">
              <thead>
                <tr>
                  <th className={ui.th}>标题 / 短链</th>
                  <th className={ui.th}>栏目</th>
                  <th className={ui.th}>状态</th>
                  <th className={ui.th}>作者</th>
                  <th className={ui.th}>版本</th>
                  <th className={ui.th}>最后更新</th>
                  <th className={`${ui.th} text-right`}>操作</th>
                </tr>
              </thead>
              <tbody>
                {visibleItems.map(article => {
                  const isAuthor = currentStaffId != null && currentStaffId === article.authorId;
                  const canEdit = isAuthor && (
                    article.reviewState === 'DRAFT'
                    || article.reviewState === 'REJECTED'
                    || (article.publicationState === 'PUBLISHED' && !article.activeRevision)
                  );
                  const canSubmit = isAuthor && (article.reviewState === 'DRAFT' || article.reviewState === 'REJECTED');
                  const canWithdrawSubmission = isAuthor && article.reviewState === 'IN_REVIEW';
                  const canWithdrawLive = article.publicationState === 'PUBLISHED' && permissions.canWithdraw;
                  const canVoidScheduled = article.pendingRevisionReviewState === 'APPROVED'
                    && Boolean(article.pendingPublishAt ?? article.publishAt)
                    && permissions.canCancelScheduledPublication;
                  const canDelete = article.publicationState !== 'PUBLISHED' && article.reviewState !== 'APPROVED' && permissions.canDelete;

                  return (
                    <tr key={article.id} className={`article-row ${ui.tr}`}>
                      <td className={`${ui.td} article-cell-title max-w-xs`} data-label="标题">
                        <div className="article-title font-medium text-fg line-clamp-1">{article.title}</div>
                        <div className={`${ui.mono} article-short-link mt-[var(--spacing-2)] truncate`}>/{article.slug}</div>
                        {article.hasUnpublishedChanges && (
                          <div className="mt-[var(--spacing-4)] text-meta text-warning">
                            线上版本保持不变，有待生效的修订
                            {article.pendingPublishAt && (
                              <span className="tabular-nums"> · 预约 {formatDateTime(article.pendingPublishAt)}</span>
                            )}
                          </div>
                        )}
                        {article.submissionWarnings && article.submissionWarnings.length > 0 && (
                          <div className="mt-[var(--spacing-4)] flex items-start gap-[var(--spacing-4)] text-meta text-warning">
                            <AlertTriangle className="mt-[var(--spacing-2)] w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0" strokeWidth={1.5} />
                            <span>提审警告：{article.submissionWarnings.join('；')}</span>
                          </div>
                        )}
                      </td>

                      <td className={`${ui.td} article-cell-category`} data-label="分类">
                        <span className="article-cell-value">
                          {article.columnName || <span className="text-fg-3">未分配栏目</span>}
                        </span>
                      </td>

                      <td className={`${ui.td} article-cell-status`} data-label="状态">
                        <StatusBadge
                          publicationState={article.publicationState}
                          reviewState={article.pendingRevisionReviewState ?? article.reviewState}
                          publishAt={article.pendingPublishAt ?? article.publishAt}
                          pendingPublishAt={article.pendingPublishAt}
                          pendingRevisionReviewState={article.pendingRevisionReviewState}
                          hasUnpublishedChanges={article.hasUnpublishedChanges}
                        />
                      </td>

                      <td className={`${ui.td} article-cell-author font-mono text-meta`} data-label="作者">
                        <span className="article-cell-value">{article.authorUsername}</span>
                      </td>

                      <td className={`${ui.td} article-cell-version font-mono text-meta text-fg-3 tabular-nums`} data-label="版本">
                        <span className="article-cell-value">v{article.version}</span>
                      </td>

                      <td className={`${ui.td} article-cell-date text-meta tabular-nums whitespace-nowrap`} data-label="更新">
                        <span className="article-cell-value">{formatDateTime(article.updatedAt)}</span>
                      </td>

                      <td className={`${ui.td} article-cell-actions text-right whitespace-nowrap`}>
                        <div className="article-row-actions inline-flex items-center justify-end gap-[var(--spacing-4)]">
                          {/* 详情与查看 */}
                          <Link to={`/articles/${article.id}/edit`} className={`${rowAction} text-accent!`}>
                            {canEdit ? '编辑' : '查看'}
                          </Link>

                          {/* 提审 */}
                          {canSubmit && (
                            <button type="button" onClick={() => onSubmitForReview(article)} className={rowAction}>
                              <Send className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                              <span>送审</span>
                            </button>
                          )}

                          {/* 撤回送审 */}
                          {canWithdrawSubmission && (
                            <button type="button" onClick={() => onWithdrawSubmission(article)} className={rowAction}>
                              <RotateCcw className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                              <span>撤回提审</span>
                            </button>
                          )}

                          {/* 线上文章撤回 */}
                          {canWithdrawLive && (
                            <button type="button" onClick={() => onWithdrawArticle(article)} className={rowDangerAction}>
                              下线撤回
                            </button>
                          )}

                          {/* 作废未来排期 */}
                          {canVoidScheduled && (
                            <button type="button" onClick={() => onVoidSchedule(article)} className={rowAction}>
                              <CalendarOff className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                              <span>作废排期</span>
                            </button>
                          )}

                          {/* 软删除 */}
                          {canDelete && (
                            <button
                              type="button"
                              onClick={() => onDeleteArticle(article)}
                              className={`${ui.btnDangerGhost} ${ui.iconSm}`}
                              title="删除该文章"
                              aria-label="删除该文章"
                            >
                              <Trash2 className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}

        {/* 分页控制 */}
        {data && data.totalPages > 1 && (
          <div className="flex items-center justify-between gap-[var(--spacing-16)] px-[var(--spacing-20)] py-[var(--spacing-12)] text-meta text-fg-3">
            <span className="tabular-nums">
              {deferredQuery ? `当前页匹配 ${visibleItems.length} 篇 · ` : ''}共 {data.total} 篇 · 第 {data.page + 1} / {data.totalPages} 页
            </span>
            <div className="flex items-center gap-[var(--spacing-8)]">
              <button
                type="button"
                disabled={page <= 0}
                onClick={() => onPageChange(page - 1)}
                className={`${ui.btnSecondary} ${ui.sm}`}
              >
                <ChevronLeft className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                <span>上一页</span>
              </button>
              <button
                type="button"
                disabled={page >= data.totalPages - 1}
                onClick={() => onPageChange(page + 1)}
                className={`${ui.btnSecondary} ${ui.sm}`}
              >
                <span>下一页</span>
                <ChevronRight className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
