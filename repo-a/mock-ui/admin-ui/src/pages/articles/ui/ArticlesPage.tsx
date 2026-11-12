import React, { useCallback, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  useCancelScheduledPublicationMutation,
  useDeleteArticleMutation,
  useGetArticleQueueQuery,
  useSubmitArticleMutation,
  useWithdrawArticleMutation,
  useWithdrawSubmissionMutation,
  type AdminArticle,
} from '../../../entities/article';
import { useSession } from '../../../entities/session';
import { errorMessage, isApiError } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import type { ArticlePermissions, ArticleTab } from '../model/types';
import { ArticlesView } from './ArticlesView';

export const ArticlesPage: React.FC = () => {
  const { currentSite, identity, hasPermission } = useSession();
  const navigate = useNavigate();
  const { toasts, addToast, dismissToast } = useToasts();

  const [activeTab, setActiveTab] = useState<ArticleTab>('DRAFT');
  const [page, setPage] = useState(0);

  const { currentData, isFetching, error } = useGetArticleQueueQuery({
    siteCode: currentSite,
    status: activeTab,
    page,
    size: 15,
    sort: '-updatedAt',
  });
  useErrorToast(error, '获取文章列表失败', addToast);

  const [submitArticle] = useSubmitArticleMutation();
  const [withdrawSubmission] = useWithdrawSubmissionMutation();
  const [withdrawArticle] = useWithdrawArticleMutation();
  const [cancelScheduledPublication] = useCancelScheduledPublicationMutation();
  const [deleteArticle] = useDeleteArticleMutation();

  const permissions = useMemo<ArticlePermissions>(
    () => ({
      canCreate: hasPermission('article:create'),
      canWithdraw: hasPermission('article:withdraw'),
      canCancelScheduledPublication: hasPermission('article:cancelScheduledPublication'),
      canDelete: hasPermission('article:delete'),
    }),
    [hasPermission]
  );

  const handleTabChange = useCallback((tab: ArticleTab) => {
    setActiveTab(tab);
    setPage(0);
  }, []);

  const handleCreateArticle = useCallback(() => navigate('/articles/new'), [navigate]);

  // 1. 提交审核
  const handleSubmitForReview = useCallback(
    async (article: AdminArticle) => {
      const note = window.prompt(`请填写送审说明（将记录在审核人队列与留痕中）：`, '已完成修订，请审核');
      if (note === null) return;
      try {
        await submitArticle({
          siteCode: currentSite,
          articleId: article.id,
          payload: { expectedVersion: article.version, note: note.trim() || undefined },
        }).unwrap();
        addToast('success', `文章《${article.title}》已成功提交至审校队列！`);
      } catch (err: unknown) {
        if (isApiError(err) && err.code === 'SUBMISSION_PROBLEMS') {
          addToast('error', `提审被拒绝：${err.problem?.detail || '文章存在未解决的规范问题'}`);
        } else {
          addToast('error', errorMessage(err, '提审失败'));
        }
      }
    },
    [currentSite, submitArticle, addToast]
  );

  // 2. 撤回送审 (回退为草稿)
  const handleWithdrawSubmission = useCallback(
    async (article: AdminArticle) => {
      if (!window.confirm(`确定要撤回《${article.title}》的提审吗？文章将退回草稿状态。`)) return;
      try {
        await withdrawSubmission({
          siteCode: currentSite,
          articleId: article.id,
          payload: { expectedVersion: article.version },
        }).unwrap();
        addToast('success', '已撤回提审，文章已恢复为草稿状态');
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '撤回提审失败'));
      }
    },
    [currentSite, withdrawSubmission, addToast]
  );

  // 3. 线上文章撤回 (Withdraw)
  const handleWithdrawArticle = useCallback(
    async (article: AdminArticle) => {
      const reason = window.prompt(`线上撤回操作（文章将从前台下线）：\n请输入撤回原因（必填）：`);
      if (!reason || !reason.trim()) return;
      try {
        await withdrawArticle({
          siteCode: currentSite,
          articleId: article.id,
          payload: { expectedVersion: article.version, reason: reason.trim() },
        }).unwrap();
        addToast('success', `文章《${article.title}》已从线上成功撤回！`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '撤回文章失败'));
      }
    },
    [currentSite, withdrawArticle, addToast]
  );

  // 4. 作废未来预约发布
  const handleVoidSchedule = useCallback(
    async (article: AdminArticle) => {
      if (!window.confirm(`确定要作废《${article.title}》的未来排期发布计划吗？`)) return;
      try {
        await cancelScheduledPublication({
          siteCode: currentSite,
          articleId: article.id,
          payload: { expectedVersion: article.version },
        }).unwrap();
        addToast('success', '已作废该文章的未来排期发布计划');
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '作废失败'));
      }
    },
    [currentSite, cancelScheduledPublication, addToast]
  );

  // 5. 软删除文章
  const handleDeleteArticle = useCallback(
    async (article: AdminArticle) => {
      if (!window.confirm(`确定要彻底删除文章《${article.title}》吗？该操作不可逆。`)) return;
      try {
        await deleteArticle({ siteCode: currentSite, articleId: article.id }).unwrap();
        addToast('success', `文章已删除`);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '删除失败'));
      }
    },
    [currentSite, deleteArticle, addToast]
  );

  return (
    <ArticlesView
      data={currentData ?? null}
      loading={isFetching && !currentData}
      activeTab={activeTab}
      page={page}
      currentStaffId={identity?.staffAccountId ?? null}
      permissions={permissions}
      toasts={toasts}
      onDismissToast={dismissToast}
      onTabChange={handleTabChange}
      onPageChange={setPage}
      onCreateArticle={handleCreateArticle}
      onSubmitForReview={handleSubmitForReview}
      onWithdrawSubmission={handleWithdrawSubmission}
      onWithdrawArticle={handleWithdrawArticle}
      onVoidSchedule={handleVoidSchedule}
      onDeleteArticle={handleDeleteArticle}
    />
  );
};
