import React from 'react';
import { Link } from 'react-router-dom';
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
  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <PageHeader
        title="文章"
        description="创作草稿、提交审核、跟踪审核结果，并管理线上文章的生命周期"
        actions={
          permissions.canCreate && (
            <button type="button" onClick={onCreateArticle} className={ui.btnPrimary}>
              <PenLine className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
              <span>新建草稿</span>
            </button>
          )
        }
      />

      {/* 状态分类选项卡 */}
      <div role="tablist" className="flex gap-[var(--spacing-4)] overflow-x-auto border-b border-line">
        {TABS.map(tab => {
          const active = activeTab === tab.key;
          return (
            <button
              key={tab.key}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => onTabChange(tab.key)}
              className={`-mb-px h-[var(--spacing-40)] px-[var(--spacing-12)] border-b-2 text-sm whitespace-nowrap transition-colors duration-150 ${
                active ? 'border-forest text-forest font-medium' : 'border-transparent text-fg-2 hover:text-fg'
              }`}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {/* 列表数据表格 */}
      <div className={`${ui.card} overflow-hidden`}>
        {loading ? (
          <div className={ui.empty}>正在加载文章</div>
        ) : !data || data.items.length === 0 ? (
          <div className={`${ui.empty} space-y-[var(--spacing-12)]`}>
            <p>该分类下暂无文章</p>
            {activeTab === 'DRAFT' && permissions.canCreate && (
              <button type="button" onClick={onCreateArticle} className={`${ui.btnSecondary} ${ui.sm}`}>
                <Plus className="w-[var(--spacing-16)] h-[var(--spacing-16)]" strokeWidth={1.5} />
                <span>创建第一篇草稿</span>
              </button>
            )}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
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
                {data.items.map(article => {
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
                    <tr key={article.id} className={ui.tr}>
                      <td className={`${ui.td} max-w-xs`}>
                        <div className="font-medium text-fg line-clamp-1">{article.title}</div>
                        <div className={`${ui.mono} mt-[var(--spacing-2)] truncate`}>/{article.slug}</div>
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

                      <td className={ui.td}>
                        {article.columnName || <span className="text-fg-3">未分配栏目</span>}
                      </td>

                      <td className={ui.td}>
                        <StatusBadge
                          publicationState={article.publicationState}
                          reviewState={article.pendingRevisionReviewState ?? article.reviewState}
                          publishAt={article.pendingPublishAt ?? article.publishAt}
                          pendingPublishAt={article.pendingPublishAt}
                          pendingRevisionReviewState={article.pendingRevisionReviewState}
                          hasUnpublishedChanges={article.hasUnpublishedChanges}
                        />
                      </td>

                      <td className={`${ui.td} font-mono text-meta`}>{article.authorUsername}</td>

                      <td className={`${ui.td} font-mono text-meta text-fg-3 tabular-nums`}>v{article.version}</td>

                      <td className={`${ui.td} text-meta tabular-nums whitespace-nowrap`}>
                        {formatDateTime(article.updatedAt)}
                      </td>

                      <td className={`${ui.td} text-right whitespace-nowrap`}>
                        <div className="inline-flex items-center justify-end gap-[var(--spacing-4)]">
                          {/* 详情与查看 */}
                          <Link to={`/articles/${article.id}/edit`} className={`${rowAction} text-forest!`}>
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
              共 {data.total} 篇 · 第 {data.page + 1} / {data.totalPages} 页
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
