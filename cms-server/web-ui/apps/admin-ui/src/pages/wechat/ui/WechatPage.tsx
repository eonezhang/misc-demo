import React, { useCallback, useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useSearchParams } from 'react-router-dom';
import { useGetColumnsQuery } from '@/entities/column';
import { useSession } from '@/entities/session';
import {
  useGetWechatAccountQuery,
  useGetWechatJobsQuery,
  useGetWechatRemoteArticlesQuery,
  useGetWechatRemoteDetailQuery,
  useRetryWechatJobMutation,
  useStartWechatImportMutation,
  useUpdateWechatAccountSettingsMutation,
  useVerifyWechatAccountMutation,
  type WechatAccount,
  type WechatJob,
  type WechatRemoteArticle,
} from '@/entities/wechat';
import { errorMessage, isApiError } from '@/shared/api';
import { useErrorToast, useToasts } from '@/shared/ui';
import type { WechatAccountForm, WechatTab } from '../model/types';
import { WechatView } from './WechatView';

const EMPTY_FORM: WechatAccountForm = {
  enabled: true,
  defaultAuthor: '',
  commentEnabled: false,
  onlyFansCanComment: false,
  expectedVersion: 0,
};

export const WechatPage: React.FC = () => {
  const { currentSite, hasPermission } = useSession();
  const { toasts, addToast, dismissToast } = useToasts();
  const [searchParams, setSearchParams] = useSearchParams();

  const rawTab = searchParams.get('tab');
  const tab: WechatTab = rawTab === 'import' || rawTab === 'jobs' ? rawTab : 'account';
  const rawArticleId = Number(searchParams.get('articleId'));
  const articleFilter = Number.isInteger(rawArticleId) && rawArticleId > 0 ? rawArticleId : undefined;

  const [source, setSource] = useState<'DRAFT' | 'PUBLISHED'>('DRAFT');
  const [remotePage, setRemotePage] = useState(0);
  const [jobsPage, setJobsPage] = useState(0);
  const [detail, setDetail] = useState<{ source: 'DRAFT' | 'PUBLISHED'; sourceId: string } | null>(null);
  const [importTarget, setImportTarget] = useState<WechatRemoteArticle | null>(null);
  const [importSlug, setImportSlug] = useState('');
  const [importColumnId, setImportColumnId] = useState('');

  const { currentData: account, isFetching, error: accountError } = useGetWechatAccountQuery(currentSite);
  const { currentData: columns } = useGetColumnsQuery(currentSite);
  const {
    currentData: remoteArticles,
    isFetching: remoteLoading,
    error: remoteError,
  } = useGetWechatRemoteArticlesQuery(
    tab === 'import' && hasPermission('wechat:import')
      ? { siteCode: currentSite, source, page: remotePage, size: 20 }
      : skipToken
  );
  const { currentData: remoteDetail, error: detailError } = useGetWechatRemoteDetailQuery(
    detail ? { siteCode: currentSite, source: detail.source, sourceId: detail.sourceId } : skipToken
  );
  const {
    currentData: jobs,
    isFetching: jobsLoading,
    error: jobsError,
  } = useGetWechatJobsQuery(
    tab === 'jobs' && hasPermission('wechat:read')
      ? { siteCode: currentSite, articleId: articleFilter, page: jobsPage, size: 20 }
      : skipToken
  );

  useErrorToast(accountError, '加载公众号账号失败', addToast);
  useErrorToast(remoteError, '拉取公众号文章列表失败', addToast);
  useErrorToast(detailError, '加载公众号文章详情失败', addToast);
  useErrorToast(jobsError, '加载公众号任务失败', addToast);

  const [formSite, setFormSite] = useState<string | null>(null);
  const [form, setForm] = useState<WechatAccountForm>(EMPTY_FORM);
  if (account && formSite !== currentSite) {
    setFormSite(currentSite);
    setForm({
      enabled: account.enabled,
      defaultAuthor: account.defaultAuthor ?? '',
      commentEnabled: account.commentEnabled,
      onlyFansCanComment: account.onlyFansCanComment,
      expectedVersion: account.version,
    });
  }

  const [updateSettings, { isLoading: savingSettings }] = useUpdateWechatAccountSettingsMutation();
  const [verifyAccount, { isLoading: verifying }] = useVerifyWechatAccountMutation();
  const [startImport, { isLoading: importing }] = useStartWechatImportMutation();
  const [retryJob, { isLoading: retrying }] = useRetryWechatJobMutation();

  const handleTabChange = useCallback(
    (next: WechatTab) => {
      const params = new URLSearchParams(searchParams);
      params.set('tab', next);
      if (next !== 'jobs') params.delete('articleId');
      setSearchParams(params);
    },
    [searchParams, setSearchParams]
  );

  const handleClearArticleFilter = useCallback(() => {
    const params = new URLSearchParams(searchParams);
    params.delete('articleId');
    setSearchParams(params);
  }, [searchParams, setSearchParams]);

  const handleFormChange = useCallback(<K extends keyof WechatAccountForm>(
    key: K,
    value: WechatAccountForm[K]
  ) => setForm(current => ({ ...current, [key]: value })), []);

  const handleSaveSettings = useCallback(async () => {
    try {
      const saved = await updateSettings({ siteCode: currentSite, payload: form }).unwrap();
      setForm(current => ({ ...current, expectedVersion: saved.version }));
      addToast('success', '公众号设置已保存');
    } catch (err: unknown) {
      if (isApiError(err) && err.code === 'WECHAT_SETTINGS_VERSION_CONFLICT') {
        addToast('warning', '设置已被他人修改，请刷新页面后重试');
      } else {
        addToast('error', errorMessage(err, '保存公众号设置失败'));
      }
    }
  }, [currentSite, form, updateSettings, addToast]);

  const handleVerify = useCallback(async () => {
    try {
      const result = await verifyAccount(currentSite).unwrap();
      if (result.verified) addToast('success', '公众号凭证验证通过');
      else addToast('warning', `凭证验证失败：${result.errorCode ?? result.message ?? '未知原因'}`);
    } catch (err: unknown) {
      addToast('error', errorMessage(err, '验证公众号凭证失败'));
    }
  }, [currentSite, verifyAccount, addToast]);

  const handleOpenImport = useCallback((item: WechatRemoteArticle) => {
    setImportTarget(item);
    setImportSlug('');
    setImportColumnId('');
  }, []);

  const handleImport = useCallback(async () => {
    if (!importTarget) return;
    try {
      const payload = {
        source: importTarget.source,
        sourceId: importTarget.sourceId,
        ...(importSlug.trim() ? { slug: importSlug.trim() } : {}),
        ...(importColumnId ? { columnId: Number(importColumnId) } : {}),
      };
      await startImport({ siteCode: currentSite, payload }).unwrap();
      addToast('success', '导入任务已创建，完成后可在文章草稿中查看');
      setImportTarget(null);
    } catch (err: unknown) {
      addToast('error', errorMessage(err, '创建导入任务失败'));
    }
  }, [importTarget, importSlug, importColumnId, currentSite, startImport, addToast]);

  const handleRetry = useCallback(
    async (job: WechatJob) => {
      if (job.state === 'UNKNOWN' && !window.confirm('请先核对公众号后台结果，确认后再重试该任务？')) return;
      const remoteModified = job.errorCode === 'WECHAT_REMOTE_DRAFT_MODIFIED';
      if (remoteModified && !window.confirm('公众号草稿已被修改，确认覆盖公众号侧内容并重试吗？')) return;
      try {
        await retryJob({
          siteCode: currentSite,
          jobId: job.jobId,
          confirmUnknownResult: job.state === 'UNKNOWN',
          confirmOverwriteRemote: remoteModified,
        }).unwrap();
        addToast('success', '重试任务已创建');
      } catch (err: unknown) {
        addToast('error', errorMessage(err, '重试公众号任务失败'));
      }
    },
    [currentSite, retryJob, addToast]
  );

  return (
    <WechatView
      tab={tab}
      account={(account ?? null) as WechatAccount | null}
      accountLoading={isFetching && !account}
      form={form}
      canManageAccount={hasPermission('wechat:accountManage')}
      canRead={hasPermission('wechat:read')}
      canImport={hasPermission('wechat:import')}
      savingSettings={savingSettings}
      verifying={verifying}
      onFormChange={handleFormChange}
      onSaveSettings={handleSaveSettings}
      onVerify={handleVerify}
      onTabChange={handleTabChange}
      source={source}
      onSourceChange={setSource}
      remoteArticles={remoteArticles?.items ?? []}
      remoteLoading={remoteLoading && !remoteArticles}
      remotePage={remotePage}
      remoteTotalPages={remoteArticles?.totalPages ?? 0}
      onRemotePageChange={setRemotePage}
      onShowDetail={setDetail}
      detail={remoteDetail ?? null}
      onCloseDetail={() => setDetail(null)}
      importTarget={importTarget}
      importSlug={importSlug}
      importColumnId={importColumnId}
      columns={columns ?? []}
      importing={importing}
      onImportSlugChange={setImportSlug}
      onImportColumnIdChange={setImportColumnId}
      onOpenImport={handleOpenImport}
      onCloseImport={() => setImportTarget(null)}
      onImport={handleImport}
      jobs={jobs?.items ?? []}
      jobsLoading={jobsLoading && !jobs}
      jobsPage={jobsPage}
      jobsTotalPages={jobs?.totalPages ?? 0}
      articleFilter={articleFilter}
      onClearArticleFilter={handleClearArticleFilter}
      onJobsPageChange={setJobsPage}
      onRetry={handleRetry}
      retrying={retrying}
      toasts={toasts}
      onDismissToast={dismissToast}
    />
  );
};
