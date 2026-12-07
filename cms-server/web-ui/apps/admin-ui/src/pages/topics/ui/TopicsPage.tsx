import { useDeferredValue, useState } from 'react';
import { Link } from 'react-router-dom';
import { Button, Input, Select } from '@cms/components';
import { StatusBadge } from '../../../entities/article';
import { useSession } from '../../../entities/session';
import { useCancelTopicScheduleMutation, useDeleteTopicMutation, useDuplicateTopicMutation, useGetTopicsQuery, useWithdrawTopicMutation, type AdminTopic, type TopicPublicationState, type TopicReviewState } from '../../../entities/topic';
import { errorMessage } from '../../../shared/api';
import { formatDateTime } from '../../../shared/lib';
import { PageHeader, ToastContainer, useToasts } from '../../../shared/ui';

export function TopicsPage() {
  const { currentSite, hasPermission } = useSession();
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [publicationState, setPublicationState] = useState<TopicPublicationState | ''>('');
  const [reviewState, setReviewState] = useState<TopicReviewState | ''>('');
  const search = useDeferredValue(query);
  const list = useGetTopicsQuery({ siteCode: currentSite, query: search.trim() || undefined, publicationState: publicationState || undefined, reviewState: reviewState || undefined, page, size: 20 });
  const [duplicateTopic] = useDuplicateTopicMutation();
  const [deleteTopic] = useDeleteTopicMutation();
  const [withdrawTopic] = useWithdrawTopicMutation();
  const [cancelSchedule] = useCancelTopicScheduleMutation();
  const { toasts, addToast, dismissToast } = useToasts();
  const run = async (action: Promise<unknown>, success: string) => {
    try { await action; addToast('success', success); }
    catch (error) { addToast('error', errorMessage(error, '操作失败，版本可能已变化')); }
  };
  const remove = (topic: AdminTopic) => {
    if (window.confirm(`确定删除专题“${topic.title}”吗？`)) void run(deleteTopic({ siteCode: currentSite, topicId: topic.id, expectedVersion: topic.version }).unwrap(), '专题已删除');
  };
  const withdraw = (topic: AdminTopic) => {
    const reason = window.prompt('线上撤回原因（必填）：');
    if (reason?.trim()) void run(withdrawTopic({ siteCode: currentSite, topicId: topic.id, payload: { expectedVersion: topic.version, reason: reason.trim() } }).unwrap(), '专题已从公开前台撤回');
  };
  return <div className="space-y-[var(--spacing-20)]"><ToastContainer toasts={toasts} onDismiss={dismissToast} />
    <PageHeader title="专题管理" description="搭建、审核并发布独立专题落地页。" actions={hasPermission('topic:create') ? <Link to="/topics/new"><Button>新建专题</Button></Link> : null} />
    <section className="rounded-lg border border-border-subtle bg-surface p-[var(--spacing-16)]"><div className="grid gap-[var(--spacing-12)] sm:grid-cols-2 xl:grid-cols-[1fr_180px_180px]"><Input type="search" aria-label="搜索专题" placeholder="搜索标题或 Slug" value={query} onChange={event => { setQuery(event.target.value); setPage(0); }} /><Select aria-label="按发布状态筛选" value={publicationState} onChange={event => { setPublicationState(event.target.value as TopicPublicationState | ''); setPage(0); }}><option value="">全部发布状态</option><option value="NOT_PUBLISHED">未上线</option><option value="PUBLISHED">已上线</option><option value="WITHDRAWN">已撤回</option></Select><Select aria-label="按审核状态筛选" value={reviewState} onChange={event => { setReviewState(event.target.value as TopicReviewState | ''); setPage(0); }}><option value="">全部审核状态</option><option value="DRAFT">草稿</option><option value="IN_REVIEW">待审核</option><option value="REJECTED">已打回</option><option value="APPROVED">审核通过</option></Select></div></section>
    <section className="overflow-hidden rounded-lg border border-border-subtle bg-surface" aria-label="专题列表">{list.isFetching && !list.currentData ? <p className="p-[var(--spacing-24)]" role="status">正在加载专题</p> : list.error ? <p className="p-[var(--spacing-24)] text-danger" role="alert">{errorMessage(list.error, '专题列表读取失败')}</p> : !list.currentData?.items.length ? <p className="p-[var(--spacing-24)] text-ink-secondary">当前筛选下暂无专题</p> : <div className="overflow-x-auto"><table className="w-full text-sm"><thead><tr className="border-b border-border-subtle text-left text-ink-secondary"><th className="p-[var(--spacing-12)]">专题</th><th className="p-[var(--spacing-12)]">状态</th><th className="p-[var(--spacing-12)]">负责人</th><th className="p-[var(--spacing-12)]">更新与预约</th><th className="p-[var(--spacing-12)]">版本</th><th className="p-[var(--spacing-12)]">操作</th></tr></thead><tbody>{list.currentData.items.map(topic => <tr className="border-b border-border-subtle last:border-0" key={topic.id}><td className="p-[var(--spacing-12)]"><Link className="font-medium text-accent" to={`/topics/${topic.id}/edit`}>{topic.title || '未命名专题'}</Link><p className="mt-[var(--spacing-4)] font-mono text-xs text-ink-tertiary">/{topic.slug || '尚未设置 Slug'}</p>{topic.warnings.length > 0 ? <p className="mt-[var(--spacing-4)] text-xs text-warning">{topic.warnings.length} 个引用待处理</p> : null}</td><td className="p-[var(--spacing-12)]"><StatusBadge publicationState={topic.publicationState} reviewState={topic.reviewState} publishAt={topic.publishAt} hasUnpublishedChanges={Boolean(topic.publishedContent && topic.publishedContent.title !== topic.title)} /></td><td className="p-[var(--spacing-12)] text-sm">{topic.authorUsername ?? `#${topic.authorId}`}</td><td className="p-[var(--spacing-12)] text-xs"><time>{formatDateTime(topic.updatedAt)}</time>{topic.publishAt ? <p className="mt-[var(--spacing-4)]">预约 {formatDateTime(topic.publishAt)}</p> : null}</td><td className="p-[var(--spacing-12)] font-mono">v{topic.version}</td><td className="p-[var(--spacing-12)]"><div className="flex flex-wrap gap-[var(--spacing-4)]"><Link to={`/topics/${topic.id}/edit`} className="inline-flex min-h-[var(--button-height-sm)] items-center text-accent">编辑 / 查看</Link>{hasPermission('topic:create') ? <Button variant="ghost" size="sm" onClick={() => void run(duplicateTopic({ siteCode: currentSite, topicId: topic.id }).unwrap(), '已复制专题')}>复制</Button> : null}{topic.publishAt && hasPermission('topic:cancelScheduledPublication') ? <Button variant="ghost" size="sm" onClick={() => void run(cancelSchedule({ siteCode: currentSite, topicId: topic.id, expectedVersion: topic.version }).unwrap(), '预约已取消')}>取消预约</Button> : null}{topic.publicationState === 'PUBLISHED' && hasPermission('topic:withdraw') ? <Button variant="ghost" size="sm" onClick={() => withdraw(topic)}>撤回上线</Button> : null}{hasPermission('topic:delete') && topic.publicationState !== 'PUBLISHED' ? <Button variant="danger" size="sm" onClick={() => remove(topic)}>删除</Button> : null}</div></td></tr>)}</tbody></table></div>}</section>
    {list.currentData && list.currentData.totalPages > 1 ? <nav className="flex items-center justify-between" aria-label="专题分页"><Button variant="secondary" size="sm" disabled={page === 0} onClick={() => setPage(value => value - 1)}>上一页</Button><span className="text-sm">第 {page + 1} / {list.currentData.totalPages} 页，共 {list.currentData.total} 个专题</span><Button variant="secondary" size="sm" disabled={page >= list.currentData.totalPages - 1} onClick={() => setPage(value => value + 1)}>下一页</Button></nav> : null}
  </div>;
}
