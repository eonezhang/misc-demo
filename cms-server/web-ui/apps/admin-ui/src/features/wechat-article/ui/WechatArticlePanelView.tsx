import React from 'react';
import { Link } from 'react-router-dom';
import { Button, Card, StatusPill, type PillTone } from '@/components';
import type { WechatArticleStatus, WechatJob } from '@/entities/wechat';
import { formatDateTime } from '@/shared/lib';
import { ToastContainer, type ToastMessage } from '@/shared/ui';

const BLOCKED_LABELS: Record<string, string> = {
  ACCOUNT_NOT_CONFIGURED: '公众号凭证未配置',
  ACCOUNT_DISABLED: '公众号账号已停用',
  ARTICLE_NOT_PUBLISHED: '文章尚未上线',
  ARTICLE_SLUG_MISSING: '文章缺少永久链接',
  ACCESS_POLICY_UNSUPPORTED: '订阅可见的文章不支持同步',
  COVER_REQUIRED: '缺少封面图片',
  JOB_RUNNING: '已有任务正在执行',
  PUBLICATION_PENDING: '发布处理中',
  ALREADY_PUBLISHED: '公众号内容已发布',
  DRAFT_OUT_OF_DATE: '文章已有新版本，请重新同步',
  QUOTA_EXCEEDED: '今日发布配额已用尽',
};

const linkStateLabel = (state: string | undefined): string =>
  ({
    NOT_SYNCED: '未同步',
    DRAFT_SYNCED: '草稿已同步',
    PUBLISHED: '已发布',
  } as Record<string, string>)[state ?? ''] ?? state ?? '—';

const jobTone = (state: string): PillTone => {
  if (state === 'SUCCEEDED') return 'success';
  if (state === 'FAILED' || state === 'UNKNOWN') return 'danger';
  return 'info';
};

const operationLabel = (operation: string): string =>
  ({
    SYNC_DRAFT: '同步草稿',
    SUBMIT_PUBLICATION: '提交发布',
    DELETE_DRAFT: '删除草稿',
    IMPORT_ARTICLE: '导入文章',
  } as Record<string, string>)[operation] ?? operation;

interface Props {
  status: WechatArticleStatus | null;
  recentJobs: WechatJob[];
  loading: boolean;
  canSync: boolean;
  canPublish: boolean;
  busy: boolean;
  onSync: (confirmOverwriteRemote: boolean) => void;
  onPublish: () => void;
  onDeleteDraft: () => void;
  onRetry: (job: WechatJob) => void;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
}

export const WechatArticlePanelView: React.FC<Props> = ({
  status,
  recentJobs,
  loading,
  canSync,
  canPublish,
  busy,
  onSync,
  onPublish,
  onDeleteDraft,
  onRetry,
  toasts,
  onDismissToast,
}) => {
  const capabilities = status?.capabilities;
  const link = status?.link;
  const lastJob = recentJobs[0] ?? null;
  const remoteModified = lastJob?.errorCode === 'WECHAT_REMOTE_DRAFT_MODIFIED';
  const activeJob = status?.activeJob ?? null;

  return (
    <Card variant="flat" padding="md" className="mt-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />
      <div className="flex flex-wrap items-start justify-between gap-[var(--spacing-12)]">
        <div>
          <h2 className="text-lg font-semibold text-ink">公众号同步</h2>
          <p className="mt-[var(--spacing-4)] text-xs text-ink-secondary">
            公众号草稿与发布状态由后台任务异步更新，本面板只反映已确认的本地事实。
          </p>
        </div>
        <Link
          to="/wechat-account"
          className="text-sm text-accent hover:underline"
        >
          公众号管理 →
        </Link>
      </div>

      {loading ? (
        <p className="text-sm text-ink-secondary">正在加载公众号状态…</p>
      ) : !status ? (
        <p className="text-sm text-ink-secondary">当前无法读取公众号状态。</p>
      ) : (
        <div className="grid gap-[var(--spacing-16)]">
          <dl className="grid gap-[var(--spacing-10)] sm:grid-cols-2">
            <div>
              <dt className="text-xs text-ink-tertiary">账号</dt>
              <dd className="text-sm text-ink">
                {status.accountState === 'VERIFIED'
                  ? `已连接 · ${status.link.remoteMediaId ? '可同步' : '待同步'}`
                  : status.accountState === 'DISABLED'
                    ? '已停用'
                    : '未配置凭证'}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-ink-tertiary">同步状态</dt>
              <dd className="text-sm text-ink">
                {linkStateLabel(link?.state)}
                {link?.outOfDate ? ' · 文章有新版本' : ''}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-ink-tertiary">发布状态</dt>
              <dd className="text-sm text-ink">
                {link?.publishStatusLabel ?? '未提交'}
                {link?.publishCheckedAt ? ` · ${formatDateTime(link.publishCheckedAt)}` : ''}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-ink-tertiary">今日剩余配额</dt>
              <dd className="text-sm text-ink">{status.publishRemaining}</dd>
            </div>
            {link?.remoteUrl && (
              <div className="sm:col-span-2">
                <dt className="text-xs text-ink-tertiary">公众号链接</dt>
                <dd className="text-sm">
                  <a href={link.remoteUrl} target="_blank" rel="noreferrer" className="text-accent hover:underline">
                    {link.remoteUrl}
                  </a>
                </dd>
              </div>
            )}
          </dl>

          {activeJob && (
            <div className="flex flex-wrap items-center gap-[var(--spacing-8)] text-sm text-ink-secondary">
              <span>当前任务：{operationLabel(activeJob.operation)}</span>
              <StatusPill tone={jobTone(activeJob.state)} size="sm">{activeJob.state}</StatusPill>
              {activeJob.errorCode && <span className="text-danger">{activeJob.errorCode}</span>}
            </div>
          )}

          {lastJob?.errorCode && (
            <p className="text-sm text-danger" role="status">
              最近任务失败：{lastJob.errorCode} · {lastJob.errorMessage ?? '请查看任务详情'}
            </p>
          )}

          {capabilities && capabilities.blockedReasons.length > 0 && (
            <ul className="flex flex-wrap gap-[var(--spacing-8)]">
              {capabilities.blockedReasons.map(reason => (
                <li key={reason} className="text-xs text-ink-secondary">
                  · {BLOCKED_LABELS[reason] ?? reason}
                </li>
              ))}
            </ul>
          )}

          <div className="flex flex-wrap items-center gap-[var(--spacing-8)]">
            {canSync && capabilities?.canSyncDraft && (
              <Button
                variant={remoteModified ? 'secondary' : 'primary'}
                size="sm"
                loading={busy}
                onClick={() => onSync(remoteModified)}
              >
                {remoteModified ? '确认覆盖并同步草稿' : '同步到公众号草稿'}
              </Button>
            )}
            {remoteModified && !capabilities?.canSyncDraft && (
              <Button variant="secondary" size="sm" loading={busy} onClick={() => onSync(true)}>
                确认覆盖并同步草稿
              </Button>
            )}
            {canPublish && capabilities?.canSubmitPublication && (
              <Button variant="secondary" size="sm" loading={busy} onClick={onPublish}>
                提交公众号发布
              </Button>
            )}
            {canSync && capabilities?.canDeleteDraft && (
              <Button variant="ghost" size="sm" loading={busy} onClick={onDeleteDraft}>
                删除公众号草稿
              </Button>
            )}
            {lastJob && (lastJob.state === 'FAILED' || lastJob.state === 'UNKNOWN') && (
              <Button variant="ghost" size="sm" loading={busy} onClick={() => onRetry(lastJob)}>
                重试任务 #{lastJob.jobId}
              </Button>
            )}
          </div>

          {recentJobs.length > 0 && (
            <div className="border-t border-border-subtle pt-[var(--spacing-12)]">
              <div className="mb-[var(--spacing-8)] flex items-center justify-between">
                <h3 className="text-sm font-medium text-ink">最近任务</h3>
                <Link to={`/wechat-account?tab=jobs&articleId=${status.articleId}`} className="text-xs text-accent hover:underline">
                  查看全部
                </Link>
              </div>
              <ul className="space-y-[var(--spacing-6)]">
                {recentJobs.map(job => (
                  <li key={job.jobId} className="flex flex-wrap items-center gap-[var(--spacing-8)] text-xs text-ink-secondary">
                    <span>#{job.jobId}</span>
                    <span>{operationLabel(job.operation)}</span>
                    <StatusPill tone={jobTone(job.state)} size="sm">{job.state}</StatusPill>
                    <span>{formatDateTime(job.createdAt)}</span>
                    {job.errorCode && <span className="text-danger">{job.errorCode}</span>}
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}
    </Card>
  );
};
