import React from 'react';
import { Link } from 'react-router-dom';
import { Button, Card, Checkbox, Input, Select, StatusPill, Switch, type PillTone } from '@/components';
import type { ColumnItem } from '@/entities/column';
import type {
  WechatAccount,
  WechatJob,
  WechatRemoteArticle,
  WechatRemoteDetail,
} from '@/entities/wechat';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import type { WechatAccountForm, WechatTab } from '../model/types';

const TABS: { key: WechatTab; label: string }[] = [
  { key: 'account', label: '账号设置' },
  { key: 'import', label: '导入文章' },
  { key: 'jobs', label: '任务记录' },
];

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
  tab: WechatTab;
  account: WechatAccount | null;
  accountLoading: boolean;
  form: WechatAccountForm;
  canManageAccount: boolean;
  canRead: boolean;
  canImport: boolean;
  savingSettings: boolean;
  verifying: boolean;
  onFormChange: <K extends keyof WechatAccountForm>(key: K, value: WechatAccountForm[K]) => void;
  onSaveSettings: () => void;
  onVerify: () => void;
  onTabChange: (tab: WechatTab) => void;

  source: 'DRAFT' | 'PUBLISHED';
  onSourceChange: (source: 'DRAFT' | 'PUBLISHED') => void;
  remoteArticles: WechatRemoteArticle[];
  remoteLoading: boolean;
  remotePage: number;
  remoteTotalPages: number;
  onRemotePageChange: (page: number) => void;
  onShowDetail: (detail: { source: 'DRAFT' | 'PUBLISHED'; sourceId: string }) => void;
  detail: WechatRemoteDetail | null;
  onCloseDetail: () => void;
  importTarget: WechatRemoteArticle | null;
  importSlug: string;
  importColumnId: string;
  columns: ColumnItem[];
  importing: boolean;
  onImportSlugChange: (value: string) => void;
  onImportColumnIdChange: (value: string) => void;
  onOpenImport: (item: WechatRemoteArticle) => void;
  onCloseImport: () => void;
  onImport: () => void;

  jobs: WechatJob[];
  jobsLoading: boolean;
  jobsPage: number;
  jobsTotalPages: number;
  articleFilter: number | undefined;
  onClearArticleFilter: () => void;
  onJobsPageChange: (page: number) => void;
  onRetry: (job: WechatJob) => void;
  retrying: boolean;

  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
}

export const WechatView: React.FC<Props> = ({
  tab,
  account,
  accountLoading,
  form,
  canManageAccount,
  canRead,
  canImport,
  savingSettings,
  verifying,
  onFormChange,
  onSaveSettings,
  onVerify,
  onTabChange,
  source,
  onSourceChange,
  remoteArticles,
  remoteLoading,
  remotePage,
  remoteTotalPages,
  onRemotePageChange,
  onShowDetail,
  detail,
  onCloseDetail,
  importTarget,
  importSlug,
  importColumnId,
  columns,
  importing,
  onImportSlugChange,
  onImportColumnIdChange,
  onOpenImport,
  onCloseImport,
  onImport,
  jobs,
  jobsLoading,
  jobsPage,
  jobsTotalPages,
  articleFilter,
  onClearArticleFilter,
  onJobsPageChange,
  onRetry,
  retrying,
  toasts,
  onDismissToast,
}) => (
  <div className="space-y-[var(--spacing-24)]">
    <ToastContainer toasts={toasts} onDismiss={onDismissToast} />
    <PageHeader
      title="公众号管理"
      description="管理本站公众号绑定、从公众号导入文章，并跟踪同步与发布任务。"
    />

    <nav aria-label="公众号管理分区" className="flex flex-wrap gap-[var(--spacing-8)]">
      {TABS.map(item => (
        <Button
          key={item.key}
          variant={tab === item.key ? 'secondary' : 'ghost'}
          size="sm"
          onClick={() => onTabChange(item.key)}
          aria-current={tab === item.key ? 'page' : undefined}
        >
          {item.label}
        </Button>
      ))}
    </nav>

    {tab === 'account' && (
      <Card variant="flat" padding="md">
        {accountLoading ? (
          <p className={ui.empty}>正在加载公众号账号…</p>
        ) : !account ? (
          <p className={ui.empty}>当前站点没有可读的公众号账号信息。</p>
        ) : (
          <div className="grid gap-[var(--spacing-20)]">
            <div className="flex flex-wrap items-center gap-[var(--spacing-10)]">
              <StatusPill tone={account.configured ? 'success' : 'neutral'} size="sm">
                {account.configured ? '已绑定' : '未绑定'}
              </StatusPill>
              <span className="text-sm text-ink-secondary">
                {account.appIdMasked ? `AppID ${account.appIdMasked}` : '凭证由部署环境注入，不保存在站点配置中'}
              </span>
              {account.lastVerificationErrorCode && (
                <span className="text-xs text-danger">最近验证失败：{account.lastVerificationErrorCode}</span>
              )}
            </div>
            {!account.configured && (
              <p className={ui.noticeWarning}>
                请运维在部署配置中注入本站公众号 appId/appSecret，并将服务出口 IP 加入公众号白名单。
              </p>
            )}

            <div className="grid gap-[var(--spacing-16)] md:grid-cols-2">
              <div className="flex items-center justify-between gap-[var(--spacing-12)]">
                <div>
                  <p className="text-sm font-medium text-ink">启用公众号同步</p>
                  <p className={ui.hint}>停用后本站所有同步与发布入口都将不可用</p>
                </div>
                <Switch
                  checked={form.enabled}
                  onCheckedChange={value => onFormChange('enabled', value)}
                  disabled={!canManageAccount}
                  aria-label="启用公众号同步"
                />
              </div>
              <div>
                <label htmlFor="wechat-author" className={ui.label}>默认作者</label>
                <Input
                  id="wechat-author"
                  value={form.defaultAuthor}
                  maxLength={8}
                  onChange={event => onFormChange('defaultAuthor', event.target.value)}
                  disabled={!canManageAccount}
                  placeholder="公众号文章署名"
                />
              </div>
              <div className="space-y-[var(--spacing-10)]">
                <Checkbox
                  checked={form.commentEnabled}
                  onChange={event => onFormChange('commentEnabled', event.target.checked)}
                  disabled={!canManageAccount}
                  label="开启公众号留言"
                />
                <Checkbox
                  checked={form.onlyFansCanComment}
                  onChange={event => onFormChange('onlyFansCanComment', event.target.checked)}
                  disabled={!canManageAccount || !form.commentEnabled}
                  label="仅粉丝可留言"
                />
              </div>
              <div className="rounded-lg bg-sunken px-[var(--spacing-16)] py-[var(--spacing-12)] text-sm text-ink-secondary">
                <p>今日发布配额：{account.publishUsed} / {account.publishLimit}</p>
                <p className="mt-[var(--spacing-4)]">剩余 {account.publishRemaining} 次</p>
                {account.lastVerifiedAt && (
                  <p className="mt-[var(--spacing-4)] text-xs text-ink-tertiary">
                    最近验证 {formatDateTime(account.lastVerifiedAt)}
                  </p>
                )}
              </div>
            </div>

            {canManageAccount && (
              <div className="flex flex-wrap gap-[var(--spacing-8)]">
                <Button variant="primary" size="sm" loading={savingSettings} onClick={onSaveSettings}>
                  保存设置
                </Button>
                <Button variant="secondary" size="sm" loading={verifying} onClick={onVerify}>
                  验证凭证
                </Button>
              </div>
            )}
          </div>
        )}
      </Card>
    )}

    {tab === 'import' && (
      <Card variant="flat" padding="md">
        {!canImport ? (
          <p className={ui.empty}>当前账号没有公众号导入权限。</p>
        ) : (
          <div className="grid gap-[var(--spacing-16)]">
            <div className="flex flex-wrap items-center justify-between gap-[var(--spacing-8)]">
              <div className="flex gap-[var(--spacing-8)]">
                <Button
                  variant={source === 'DRAFT' ? 'secondary' : 'ghost'}
                  size="sm"
                  onClick={() => onSourceChange('DRAFT')}
                >
                  草稿箱
                </Button>
                <Button
                  variant={source === 'PUBLISHED' ? 'secondary' : 'ghost'}
                  size="sm"
                  onClick={() => onSourceChange('PUBLISHED')}
                >
                  已发布
                </Button>
              </div>
              <p className={ui.hint}>只读取本账号内容；每页最多 20 条。</p>
            </div>

            {remoteLoading ? (
              <p className={ui.empty}>正在拉取公众号文章…</p>
            ) : remoteArticles.length === 0 ? (
              <p className={ui.empty}>公众号侧暂无可导入内容。</p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[calc(var(--spacing)*160)]">
                  <thead>
                    <tr>
                      <th className={ui.th}>标题</th>
                      <th className={ui.th}>作者</th>
                      <th className={ui.th}>更新时间</th>
                      <th className={ui.th}>状态</th>
                      <th className={ui.th}>操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    {remoteArticles.map(item => (
                      <tr key={`${item.source}:${item.sourceId}`} className={ui.tr}>
                        <td className={ui.td}>
                          <p className="font-medium text-ink">{item.title || '（无标题）'}</p>
                          <p className={ui.mono}>{item.sourceId}</p>
                        </td>
                        <td className={ui.td}>{item.author || '—'}</td>
                        <td className={ui.td}>{item.updatedAt ? formatDateTime(item.updatedAt) : '—'}</td>
                        <td className={ui.td}>
                          <StatusPill tone={item.imported ? 'success' : 'neutral'} size="sm">
                            {item.imported ? '已导入' : '未导入'}
                          </StatusPill>
                        </td>
                        <td className={ui.td}>
                          <div className="flex flex-wrap gap-[var(--spacing-6)]">
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => onShowDetail({ source: item.source, sourceId: item.sourceId })}
                            >
                              详情
                            </Button>
                            {!item.imported && (
                              <Button variant="secondary" size="sm" onClick={() => onOpenImport(item)}>
                                导入
                              </Button>
                            )}
                            {item.imported && item.importedArticleId && (
                              <Link
                                to={`/articles/${item.importedArticleId}/edit`}
                                className="inline-flex items-center px-[var(--spacing-10)] text-sm text-accent hover:underline"
                              >
                                查看草稿
                              </Link>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            {remoteTotalPages > 1 && (
              <div className="flex items-center justify-end gap-[var(--spacing-8)]">
                <Button variant="ghost" size="sm" disabled={remotePage === 0} onClick={() => onRemotePageChange(remotePage - 1)}>
                  上一页
                </Button>
                <span className="text-xs text-ink-secondary">{remotePage + 1} / {remoteTotalPages}</span>
                <Button
                  variant="ghost"
                  size="sm"
                  disabled={remotePage + 1 >= remoteTotalPages}
                  onClick={() => onRemotePageChange(remotePage + 1)}
                >
                  下一页
                </Button>
              </div>
            )}
          </div>
        )}
      </Card>
    )}

    {tab === 'jobs' && (
      <Card variant="flat" padding="md">
        {!canRead ? (
          <p className={ui.empty}>当前账号没有公众号任务读取权限。</p>
        ) : (
          <div className="grid gap-[var(--spacing-16)]">
            {articleFilter && (
              <div className="flex items-center gap-[var(--spacing-8)]">
                <p className={ui.hint}>仅显示文章 #{articleFilter} 的任务。</p>
                <Button variant="ghost" size="sm" onClick={onClearArticleFilter}>清除筛选</Button>
              </div>
            )}
            {jobsLoading ? (
              <p className={ui.empty}>正在加载任务…</p>
            ) : jobs.length === 0 ? (
              <p className={ui.empty}>暂无公众号任务。</p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[calc(var(--spacing)*180)]">
                  <thead>
                    <tr>
                      <th className={ui.th}>任务</th>
                      <th className={ui.th}>类型</th>
                      <th className={ui.th}>状态</th>
                      <th className={ui.th}>文章</th>
                      <th className={ui.th}>错误码</th>
                      <th className={ui.th}>创建时间</th>
                      <th className={ui.th}>操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    {jobs.map(job => (
                      <tr key={job.jobId} className={ui.tr}>
                        <td className={ui.td}>#{job.jobId}</td>
                        <td className={ui.td}>{operationLabel(job.operation)}</td>
                        <td className={ui.td}>
                          <StatusPill tone={jobTone(job.state)} size="sm">{job.state}</StatusPill>
                        </td>
                        <td className={ui.td}>{job.articleId ? `#${job.articleId}` : '—'}</td>
                        <td className={ui.td}>
                          {job.errorCode ? <span className="text-danger">{job.errorCode}</span> : '—'}
                        </td>
                        <td className={ui.td}>{formatDateTime(job.createdAt)}</td>
                        <td className={ui.td}>
                          {(job.state === 'FAILED' || job.state === 'UNKNOWN') && (
                            <Button variant="ghost" size="sm" loading={retrying} onClick={() => onRetry(job)}>
                              重试
                            </Button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            {jobsTotalPages > 1 && (
              <div className="flex items-center justify-end gap-[var(--spacing-8)]">
                <Button variant="ghost" size="sm" disabled={jobsPage === 0} onClick={() => onJobsPageChange(jobsPage - 1)}>
                  上一页
                </Button>
                <span className="text-xs text-ink-secondary">{jobsPage + 1} / {jobsTotalPages}</span>
                <Button
                  variant="ghost"
                  size="sm"
                  disabled={jobsPage + 1 >= jobsTotalPages}
                  onClick={() => onJobsPageChange(jobsPage + 1)}
                >
                  下一页
                </Button>
              </div>
            )}
          </div>
        )}
      </Card>
    )}

    {detail && (
      <div className={ui.overlay}>
        <div
          className={`${ui.dialog} m-auto max-h-[90vh] w-[calc(100%-2rem)] max-w-2xl overflow-y-auto p-[var(--spacing-24)]`}
          role="dialog"
          aria-modal="true"
          aria-labelledby="wechat-detail-title"
        >
          <div className="flex items-start justify-between gap-[var(--spacing-12)]">
            <div>
              <h2 id="wechat-detail-title" className="text-lg font-semibold text-ink">
                {detail.title || '（无标题）'}
              </h2>
              <p className={ui.mono}>{detail.source} · {detail.sourceId}</p>
            </div>
            <Button variant="ghost" size="sm" onClick={onCloseDetail}>关闭</Button>
          </div>
          <div className="mt-[var(--spacing-16)] grid gap-[var(--spacing-12)] text-sm text-ink-secondary">
            <p>{detail.digest || '（无摘要）'}</p>
            {detail.importedArticleId && (
              <Link to={`/articles/${detail.importedArticleId}/edit`} className="text-accent hover:underline">
                已导入 CMS 草稿 #{detail.importedArticleId}
              </Link>
            )}
            <pre className="whitespace-pre-wrap rounded-lg bg-sunken p-[var(--spacing-12)] text-xs text-ink">
              {detail.contentPreview || '（暂无正文）'}
            </pre>
          </div>
        </div>
      </div>
    )}

    {importTarget && (
      <div className={ui.overlay}>
        <div
          className={`${ui.dialog} m-auto w-[calc(100%-2rem)] max-w-md p-[var(--spacing-24)]`}
          role="dialog"
          aria-modal="true"
          aria-labelledby="wechat-import-title"
        >
          <h2 id="wechat-import-title" className="text-lg font-semibold text-ink">
            导入《{importTarget.title || '无标题'}》
          </h2>
          <p className="mt-[var(--spacing-8)] text-sm text-ink-secondary">
            导入会创建 CMS 草稿，并把正文图片下载到本站媒体库；仍需按正常流程提审。
          </p>
          <div className="mt-[var(--spacing-16)] grid gap-[var(--spacing-12)]">
            <div>
              <label htmlFor="wechat-import-slug" className={ui.label}>Slug（可选）</label>
              <Input
                id="wechat-import-slug"
                value={importSlug}
                onChange={event => onImportSlugChange(event.target.value)}
                placeholder="留空自动生成 wx-…"
              />
            </div>
            <div>
              <label htmlFor="wechat-import-column" className={ui.label}>栏目（可选）</label>
              <Select
                id="wechat-import-column"
                value={importColumnId}
                onChange={event => onImportColumnIdChange(event.target.value)}
              >
                <option value="">不指定栏目</option>
                {columns.map(column => (
                  <option key={column.id} value={column.id}>{column.name}</option>
                ))}
              </Select>
            </div>
          </div>
          <div className="mt-[var(--spacing-20)] flex justify-end gap-[var(--spacing-8)]">
            <Button variant="secondary" size="sm" onClick={onCloseImport}>取消</Button>
            <Button variant="primary" size="sm" loading={importing} onClick={onImport}>开始导入</Button>
          </div>
        </div>
      </div>
    )}
  </div>
);
