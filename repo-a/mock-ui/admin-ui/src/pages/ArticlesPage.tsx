import React, { useEffect, useState, useCallback } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { adminApi, AdminApiError } from '../api/client';
import { AdminArticle, PageResponse } from '../api/types';
import { StatusBadge } from '../components/StatusBadge';
import { ToastContainer, ToastMessage } from '../components/Toast';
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

export const ArticlesPage: React.FC = () => {
  const { currentSite, identity, hasPermission } = useAuth();
  const navigate = useNavigate();

  const [activeTab, setActiveTab] = useState<'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED'>('DRAFT');
  const [data, setData] = useState<PageResponse<AdminArticle> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const addToast = (type: 'success' | 'warning' | 'error', text: string) => {
    const id = String(Date.now());
    setToasts(prev => [...prev, { id, type, text }]);
    setTimeout(() => {
      setToasts(prev => prev.filter(t => t.id !== id));
    }, 4000);
  };

  const fetchArticles = useCallback(() => {
    setLoading(true);
    adminApi
      .getArticleQueue(currentSite, {
        status: activeTab,
        page,
        size: 15,
        sort: '-updatedAt',
      })
      .then(res => {
        setData(res);
        setLoading(false);
      })
      .catch((err: unknown) => {
        addToast('error', (err as Error).message || '获取文章列表失败');
        setLoading(false);
      });
  }, [currentSite, activeTab, page]);

  useEffect(() => {
    fetchArticles();
  }, [fetchArticles]);

  // 1. 提交审核
  const handleSubmitForReview = async (article: AdminArticle) => {
    const note = window.prompt(`请填写送审说明（将记录在审核人队列与留痕中）：`, '已完成修订，请审核');
    if (note === null) return;
    try {
      await adminApi.submitArticle(currentSite, article.id, {
        expectedVersion: article.version,
        note: note.trim() || undefined,
      });
      addToast('success', `文章《${article.title}》已成功提交至审校队列！`);
      fetchArticles();
    } catch (err: unknown) {
      if (err instanceof AdminApiError && err.code === 'SUBMISSION_PROBLEMS') {
        addToast('error', `提审被拒绝：${err.detail || '文章存在未解决的规范问题'}`);
      } else {
        addToast('error', (err as Error).message || '提审失败');
      }
    }
  };

  // 2. 撤回送审 (回退为草稿)
  const handleWithdrawSubmission = async (article: AdminArticle) => {
    if (!window.confirm(`确定要撤回《${article.title}》的提审吗？文章将退回草稿状态。`)) return;
    try {
      await adminApi.withdrawSubmission(currentSite, article.id, {
        expectedVersion: article.version,
      });
      addToast('success', '已撤回提审，文章已恢复为草稿状态');
      fetchArticles();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '撤回提审失败');
    }
  };

  // 3. 线上文章撤回 (Withdraw)
  const handleWithdrawArticle = async (article: AdminArticle) => {
    const reason = window.prompt(`线上撤回操作（文章将从前台下线）：\n请输入撤回原因（必填）：`);
    if (!reason || !reason.trim()) return;
    try {
      await adminApi.withdrawArticle(currentSite, article.id, {
        expectedVersion: article.version,
        reason: reason.trim(),
      });
      addToast('success', `文章《${article.title}》已从线上成功撤回！`);
      fetchArticles();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '撤回文章失败');
    }
  };

  // 4. 作废未来预约发布
  const handleVoidSchedule = async (article: AdminArticle) => {
    if (!window.confirm(`确定要作废《${article.title}》的未来排期发布计划吗？`)) return;
    try {
      await adminApi.cancelScheduledPublication(currentSite, article.id, {
        expectedVersion: article.version,
      });
      addToast('success', '已作废该文章的未来排期发布计划');
      fetchArticles();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '作废失败');
    }
  };

  // 5. 软删除文章
  const handleDeleteArticle = async (article: AdminArticle) => {
    if (!window.confirm(`确定要彻底删除文章《${article.title}》吗？该操作不可逆。`)) return;
    try {
      await adminApi.deleteArticle(currentSite, article.id);
      addToast('success', `文章已删除`);
      fetchArticles();
    } catch (err: unknown) {
      addToast('error', (err as Error).message || '删除失败');
    }
  };

  return (
    <div className="space-y-6">
      <ToastContainer toasts={toasts} onDismiss={id => setToasts(t => t.filter(x => x.id !== id))} />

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

        {hasPermission('article:create') && (
          <button
            type="button"
            onClick={() => navigate('/articles/new')}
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
            onClick={() => {
              setActiveTab(tab.key as typeof activeTab);
              setPage(0);
            }}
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
            {activeTab === 'DRAFT' && hasPermission('article:create') && (
              <button
                type="button"
                onClick={() => navigate('/articles/new')}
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
                  const isAuthor = identity != null && identity.staffAccountId === article.authorId;
                  const canEdit = isAuthor && (
                    article.reviewState === 'DRAFT'
                    || article.reviewState === 'REJECTED'
                    || (article.publicationState === 'PUBLISHED' && !article.activeRevision)
                  );
                  const canSubmit = isAuthor && (article.reviewState === 'DRAFT' || article.reviewState === 'REJECTED');
                  const canWithdrawSubmission = isAuthor && article.reviewState === 'IN_REVIEW';
                  const canWithdrawLive = article.publicationState === 'PUBLISHED' && hasPermission('article:withdraw');
                  const canVoidScheduled = article.pendingRevisionReviewState === 'APPROVED'
                    && Boolean(article.pendingPublishAt ?? article.publishAt)
                    && hasPermission('article:cancelScheduledPublication');
                  const canDelete = article.publicationState !== 'PUBLISHED' && article.reviewState !== 'APPROVED' && hasPermission('article:delete');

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
                            onClick={() => handleSubmitForReview(article)}
                            className="text-[#2b5aa0] font-semibold hover:underline inline-flex items-center gap-0.5"
                          >
                            <Send className="w-3 h-3" /> 送审
                          </button>
                        )}

                        {/* 撤回送审 */}
                        {canWithdrawSubmission && (
                          <button
                            type="button"
                            onClick={() => handleWithdrawSubmission(article)}
                            className="text-terracotta font-semibold hover:underline inline-flex items-center gap-0.5"
                          >
                            <RotateCcw className="w-3 h-3" /> 撤回提审
                          </button>
                        )}

                        {/* 线上文章撤回 */}
                        {canWithdrawLive && (
                          <button
                            type="button"
                            onClick={() => handleWithdrawArticle(article)}
                            className="text-[#9e3a3a] font-semibold hover:underline"
                          >
                            下线撤回
                          </button>
                        )}

                        {/* 作废未来排期 */}
                        {canVoidScheduled && (
                          <button
                            type="button"
                            onClick={() => handleVoidSchedule(article)}
                            className="text-amber-700 font-semibold hover:underline inline-flex items-center gap-0.5"
                          >
                            <CalendarOff className="w-3 h-3" /> 作废排期
                          </button>
                        )}

                        {/* 软删除 */}
                        {canDelete && (
                          <button
                            type="button"
                            onClick={() => handleDeleteArticle(article)}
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
                onClick={() => setPage(page - 1)}
                className="px-3 py-1.5 rounded-lg border border-[#d6e0d3] bg-white disabled:opacity-40"
              >
                <ArrowLeft className="w-3.5 h-3.5 inline mr-1" /> 上一页
              </button>
              <button
                type="button"
                disabled={page >= data.totalPages - 1}
                onClick={() => setPage(page + 1)}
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
