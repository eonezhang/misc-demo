import React from 'react';
import { Link } from 'react-router-dom';
import { StatusBadge, type AdminArticle } from '../../../entities/article';
import type { PageResponse } from '../../../shared/api';
import { ToastContainer, type ToastMessage } from '../../../shared/ui';
import type { ArticlePermissions, ArticleTab } from '../model/types';
import {
  PenTool,
  Send,
  RotateCcw,
  Trash2,
  CalendarOff,
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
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
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      {/* 头部标题与新建按钮 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-[#e2ebd9] pb-6">
        <div>
          <p className="text-[11px] font-bold text-terracotta tracking-wider uppercase mb-1">
            Article Management / 文章工作台
          </p>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-ink">
            文章内容管理
          </h1>
          <p className="text-xs text-[#718573] mt-1">
            支持作者创作草稿、提审、审核结果跟踪与线上文章生命周期治理
          </p>
        </div>

        {permissions.canCreate && (
          <button
            type="button"
            onClick={onCreateArticle}
            className="inline-flex items-center gap-2 bg-forest hover:bg-forest-dark text-white px-4 py-2.5 rounded-xl text-xs font-semibold shadow transition-colors"
          >
            <PenTool className="w-3.5 h-3.5" />
            <span>新建文章草稿</span>
          </button>
        )}
      </div>

      {/* 状态分类选项卡 */}
      <div className="flex border-b border-[#e4ebe0] gap-2 overflow-x-auto text-xs font-semibold">
        {[
          { key: 'DRAFT', label: '草稿箱 (DRAFT)' },
          { key: 'IN_REVIEW', label: '待审核 (IN_REVIEW)' },
          { key: 'REJECTED', label: '被打回 (REJECTED)' },
          { key: 'APPROVED', label: '已通过 / 线上 (APPROVED)' },
        ].map(tab => (
          <button
            key={tab.key}
            type="button"
            onClick={() => onTabChange(tab.key as ArticleTab)}
            className={`px-4 py-3 border-b-2 transition-colors whitespace-nowrap ${
              activeTab === tab.key
                ? 'border-forest text-forest font-bold bg-white/50'
                : 'border-transparent text-[#718573] hover:text-ink'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {/* 列表数据表格 */}
      <div className="bg-white rounded-2xl border border-[#e1e9db] overflow-hidden shadow-sm">
        {loading ? (
          <div className="py-20 text-center text-xs text-[#788e7b]">正在加载文章数据...</div>
        ) : !data || data.items.length === 0 ? (
          <div className="py-20 text-center text-xs text-[#7c9180] space-y-2">
            <p>该分类下暂无文章数据。</p>
            {activeTab === 'DRAFT' && permissions.canCreate && (
              <button
                type="button"
                onClick={onCreateArticle}
                className="text-forest font-semibold hover:underline"
              >
                + 立即创建第一篇草稿
              </button>
            )}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs text-ink">
              <thead className="bg-[#f7f9f5] border-b border-[#e5ece2] text-[#6e8271] font-semibold">
                <tr>
                  <th className="py-3 px-4">文章标题 / 永久短链 (Slug)</th>
                  <th className="py-3 px-4">所属栏目</th>
                  <th className="py-3 px-4">状态标识</th>
                  <th className="py-3 px-4">作者</th>
                  <th className="py-3 px-4">版本 (v)</th>
                  <th className="py-3 px-4">最后更新</th>
                  <th className="py-3 px-4 text-right">操作</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#edf3eb]">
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
                    <tr key={article.id} className="hover:bg-[#fafbf9] transition-colors">
                      <td className="py-3.5 px-4 max-w-xs">
                        <div className="font-semibold text-ink line-clamp-1">{article.title}</div>
                        <div className="text-[11px] text-[#869989] font-mono mt-0.5 truncate">
                          /{article.slug}
                        </div>
                        {article.hasUnpublishedChanges && (
                          <div className="mt-1 text-[10px] font-semibold text-amber-700">
                            当前线上版本保持不变，存在待生效 Revision
                            {article.pendingPublishAt ? ` · 预约 ${new Date(article.pendingPublishAt).toLocaleString()}` : ''}
                          </div>
                        )}
                        {article.submissionWarnings && article.submissionWarnings.length > 0 && (
                          <div className="flex items-center gap-1 text-[10px] text-amber-700 mt-1">
                            <AlertTriangle className="w-3 h-3 shrink-0" />
                            <span>提审警告: {article.submissionWarnings.join('; ')}</span>
                          </div>
                        )}
                      </td>

                      <td className="py-3.5 px-4 text-[#5f7563]">
                        {article.columnName || '未分配栏目'}
                      </td>

                      <td className="py-3.5 px-4">
                        <StatusBadge
                          publicationState={article.publicationState}
                          reviewState={article.pendingRevisionReviewState ?? article.reviewState}
                          publishAt={article.pendingPublishAt ?? article.publishAt}
                          pendingPublishAt={article.pendingPublishAt}
                          pendingRevisionReviewState={article.pendingRevisionReviewState}
                          hasUnpublishedChanges={article.hasUnpublishedChanges}
                        />
                      </td>

                      <td className="py-3.5 px-4 font-mono text-[11px] text-[#6d8271]">
                        {article.authorUsername}
                      </td>

                      <td className="py-3.5 px-4 font-mono text-[11px] text-[#8aa08d]">
                        v{article.version}
                      </td>

                      <td className="py-3.5 px-4 text-[#7e9282] text-[11px] whitespace-nowrap">
                        {new Date(article.updatedAt).toLocaleString()}
                      </td>

                      <td className="py-3.5 px-4 text-right whitespace-nowrap space-x-2">
                        {/* 详情与查看 */}
                        <Link
                          to={`/articles/${article.id}/edit`}
                          className="text-forest font-semibold hover:underline"
                        >
                          {canEdit ? '编辑' : '查看'}
                        </Link>

                        {/* 提审 */}
                        {canSubmit && (
                          <button
                            type="button"
                            onClick={() => onSubmitForReview(article)}
                            className="text-[#2b5aa0] font-semibold hover:underline inline-flex items-center gap-0.5"
                          >
                            <Send className="w-3 h-3" /> 送审
                          </button>
                        )}

                        {/* 撤回送审 */}
                        {canWithdrawSubmission && (
                          <button
                            type="button"
                            onClick={() => onWithdrawSubmission(article)}
                            className="text-terracotta font-semibold hover:underline inline-flex items-center gap-0.5"
                          >
                            <RotateCcw className="w-3 h-3" /> 撤回提审
                          </button>
                        )}

                        {/* 线上文章撤回 */}
                        {canWithdrawLive && (
                          <button
                            type="button"
                            onClick={() => onWithdrawArticle(article)}
                            className="text-[#9e3a3a] font-semibold hover:underline"
                          >
                            下线撤回
                          </button>
                        )}

                        {/* 作废未来排期 */}
                        {canVoidScheduled && (
                          <button
                            type="button"
                            onClick={() => onVoidSchedule(article)}
                            className="text-amber-700 font-semibold hover:underline inline-flex items-center gap-0.5"
                          >
                            <CalendarOff className="w-3 h-3" /> 作废排期
                          </button>
                        )}

                        {/* 软删除 */}
                        {canDelete && (
                          <button
                            type="button"
                            onClick={() => onDeleteArticle(article)}
                            className="text-[#aa3333] hover:text-red-700 font-semibold"
                            title="软删除该文章"
                          >
                            <Trash2 className="w-3.5 h-3.5 inline" />
                          </button>
                        )}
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
          <div className="p-4 bg-[#f8faf6] border-t border-[#e5ebe0] flex items-center justify-between text-xs text-[#718573]">
            <span>
              共 {data.total} 篇 · 当前第 {data.page + 1} / {data.totalPages} 页
            </span>
            <div className="flex items-center gap-2">
              <button
                type="button"
                disabled={page <= 0}
                onClick={() => onPageChange(page - 1)}
                className="px-3 py-1.5 rounded-lg border border-[#d6e0d3] bg-white disabled:opacity-40"
              >
                <ArrowLeft className="w-3.5 h-3.5 inline mr-1" /> 上一页
              </button>
              <button
                type="button"
                disabled={page >= data.totalPages - 1}
                onClick={() => onPageChange(page + 1)}
                className="px-3 py-1.5 rounded-lg border border-[#d6e0d3] bg-white disabled:opacity-40"
              >
                下一页 <ArrowRight className="w-3.5 h-3.5 inline ml-1" />
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
