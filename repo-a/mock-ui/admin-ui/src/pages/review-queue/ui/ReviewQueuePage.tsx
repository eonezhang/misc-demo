import React, { useCallback, useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import {
  useGetArticleDiffQuery,
  useGetArticleQueueQuery,
  useGetReviewRecordsQuery,
  useReviewArticleMutation,
  type AdminArticle,
  type ReviewRecord,
} from '../../../entities/article';
import { useSession } from '../../../entities/session';
import { errorMessage, isApiError } from '../../../shared/api';
import { useErrorToast, useToasts } from '../../../shared/ui';
import { toReviewDecision, type ReviewDecisionForm } from '../model/reviewDecision';
import { ReviewQueueView } from './ReviewQueueView';

const EMPTY_QUEUE: AdminArticle[] = [];
const EMPTY_RECORDS: ReviewRecord[] = [];

export const ReviewQueuePage: React.FC = () => {
  const { currentSite, identity } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();
  const [selectedArticle, setSelectedArticle] = useState<AdminArticle | null>(null);

  const {
    currentData: queuePage,
    isFetching: queueFetching,
    error: queueError,
  } = useGetArticleQueueQuery({
    siteCode: currentSite,
    status: 'IN_REVIEW',
    sort: '-submittedAt',
    size: 50,
  });
  useErrorToast(queueError, '获取审校队列失败', addToast);

  const selectedRef = selectedArticle ? { siteCode: currentSite, articleId: selectedArticle.id } : skipToken;
  const { currentData: reviewRecords = EMPTY_RECORDS } = useGetReviewRecordsQuery(selectedRef);
  const {
    currentData: articleDiff,
    isFetching: diffFetching,
    error: diffQueryError,
  } = useGetArticleDiffQuery(selectedRef);

  const [reviewArticle, { isLoading: submitting }] = useReviewArticleMutation();

  const handleDecide = useCallback(
    async (form: ReviewDecisionForm) => {
      if (!selectedArticle) return;

      const result = toReviewDecision(form);
      if (!result.ok) {
        addToast('warning', result.warning);
        return;
      }

      try {
        await reviewArticle({
          siteCode: currentSite,
          articleId: selectedArticle.id,
          payload: { expectedVersion: selectedArticle.version, ...result.payload },
        }).unwrap();
        addToast('success', result.successText);
        setSelectedArticle(null);
      } catch (err: unknown) {
        if (isApiError(err) && err.code === 'SELF_REVIEW_FORBIDDEN') {
          addToast('error', '系统硬性禁止自审自批：作者不能审核自己提交的文章！');
        } else if (isApiError(err) && err.status === 409) {
          addToast('error', '并发冲突 (409)：该稿件已被他人审核处理！');
        } else {
          addToast('error', errorMessage(err, '执行审核失败'));
        }
      }
    },
    [currentSite, selectedArticle, reviewArticle, addToast]
  );

  return (
    <ReviewQueueView
      queue={queuePage?.items ?? EMPTY_QUEUE}
      total={queuePage?.total ?? 0}
      loading={queueFetching && !queuePage}
      currentStaffId={identity?.staffAccountId ?? null}
      selectedArticle={selectedArticle}
      reviewRecords={reviewRecords}
      articleDiff={articleDiff ?? null}
      diffLoading={diffFetching && !articleDiff}
      diffError={diffQueryError ? errorMessage(diffQueryError, '当前无法加载版本差异') : null}
      submitting={submitting}
      toasts={toasts}
      onDismissToast={dismissToast}
      onOpenReview={setSelectedArticle}
      onCloseReview={() => setSelectedArticle(null)}
      onDecide={handleDecide}
    />
  );
};
