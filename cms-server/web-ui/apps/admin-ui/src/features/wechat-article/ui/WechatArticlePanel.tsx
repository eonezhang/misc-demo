import React, { useCallback } from 'react';
import { useSession } from '@/entities/session';
import {
  useDeleteWechatDraftMutation,
  useGetWechatArticleStatusQuery,
  useGetWechatJobsQuery,
  useRetryWechatJobMutation,
  useSubmitWechatPublicationMutation,
  useSyncWechatDraftMutation,
  type WechatJob,
} from '@/entities/wechat';
import { errorMessage } from '@/shared/api';
import { useErrorToast, useToasts } from '@/shared/ui';
import { WechatArticlePanelView } from './WechatArticlePanelView';

interface Props {
  articleId: number;
  version: number;
}

/** 文章编辑器里的公众号面板：只读状态 + 异步任务入口，所有确认都在本地完成。 */
export const WechatArticlePanel: React.FC<Props> = ({ articleId, version }) => {
  const { currentSite, hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();

  const [syncDraft, { isLoading: syncing }] = useSyncWechatDraftMutation();
  const [submitPublication, { isLoading: publishing }] = useSubmitWechatPublicationMutation();
  const [deleteDraft, { isLoading: deleting }] = useDeleteWechatDraftMutation();
  const [retryJob, { isLoading: retrying }] = useRetryWechatJobMutation();

  const {
    currentData: status,
    isFetching,
    error,
  } = useGetWechatArticleStatusQuery(
    { siteCode: currentSite, articleId },
    { pollingInterval: 8000 }
  );
  const { currentData: jobs } = useGetWechatJobsQuery(
    { siteCode: currentSite, articleId, size: 5 },
    { pollingInterval: 8000 }
  );
  useErrorToast(error, '加载公众号状态失败', addToast);

  const run = useCallback(
    async (task: () => Promise<unknown>, success: string, failure: string) => {
      try {
        await task();
        addToast('success', success);
      } catch (err: unknown) {
        addToast('error', errorMessage(err, failure));
      }
    },
    [addToast]
  );

  const handleSync = useCallback(
    (confirmOverwriteRemote: boolean) =>
      run(
        () =>
          syncDraft({
            siteCode: currentSite,
            articleId,
            expectedVersion: version,
            confirmOverwriteRemote,
          }).unwrap(),
        '公众号草稿同步任务已创建',
        '发起草稿同步失败'
      ),
    [currentSite, articleId, version, syncDraft, run]
  );

  const handlePublish = useCallback(() => {
    if (!window.confirm('公众号发布不可修改或撤回，确认提交发布吗？')) return;
    void run(
      () =>
        submitPublication({
          siteCode: currentSite,
          articleId,
          expectedVersion: version,
        }).unwrap(),
      '公众号发布任务已创建',
      '提交公众号发布失败'
    );
  }, [currentSite, articleId, version, submitPublication, run]);

  const handleDeleteDraft = useCallback(() => {
    if (!window.confirm('确认删除公众号草稿？已发布内容不支持撤回。')) return;
    void run(
      () => deleteDraft({ siteCode: currentSite, articleId, expectedVersion: version }).unwrap(),
      '公众号草稿删除任务已创建',
      '删除公众号草稿失败'
    );
  }, [currentSite, articleId, version, deleteDraft, run]);

  const handleRetry = useCallback(
    (job: WechatJob) => {
      const remoteModified = job.errorCode === 'WECHAT_REMOTE_DRAFT_MODIFIED';
      if (job.state === 'UNKNOWN' && !window.confirm('请先核对公众号后台结果，确认后再重试该任务？')) {
        return;
      }
      if (remoteModified && !window.confirm('公众号草稿已被修改，确认覆盖公众号侧内容并重试吗？')) {
        return;
      }
      void run(
        () =>
          retryJob({
            siteCode: currentSite,
            jobId: job.jobId,
            confirmUnknownResult: job.state === 'UNKNOWN',
            confirmOverwriteRemote: remoteModified,
          }).unwrap(),
        '重试任务已创建',
        '重试公众号任务失败'
      );
    },
    [currentSite, retryJob, run]
  );

  return (
    <WechatArticlePanelView
      status={status ?? null}
      recentJobs={jobs?.items ?? []}
      loading={isFetching && !status}
      canSync={hasPermission('wechat:sync')}
      canPublish={hasPermission('wechat:publish')}
      busy={syncing || publishing || deleting || retrying}
      onSync={handleSync}
      onPublish={handlePublish}
      onDeleteDraft={handleDeleteDraft}
      onRetry={handleRetry}
      toasts={toasts}
      onDismissToast={dismissToast}
    />
  );
};
