import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Button, Input, Textarea, TopicRenderer } from '@cms/components';
import { useSession } from '../../../entities/session';
import { useGetTopicDiffQuery, useGetTopicPreviewQuery, useGetTopicRecordsQuery, useGetTopicReviewQueueQuery, useReviewTopicMutation, type AdminTopic, type TopicBlockChange, type TopicWarning } from '../../../entities/topic';
import { errorMessage, isApiError } from '../../../shared/api';
import { formatDateTime } from '../../../shared/lib';
import { PageHeader, ToastContainer, useToasts } from '../../../shared/ui';

export function TopicReviewsPage() {
  const { currentSite, identity, hasPermission } = useSession();
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState<AdminTopic | null>(null);
  const queue = useGetTopicReviewQueueQuery({ siteCode: currentSite, page, size: 20 });
  const [decision, setDecision] = useState<'APPROVE' | 'REJECT'>('APPROVE');
  const [reason, setReason] = useState('');
  const [publishAt, setPublishAt] = useState('');
  const [reviewTopic, { isLoading }] = useReviewTopicMutation();
  const { toasts, addToast, dismissToast } = useToasts();
  const closeButton = useRef<HTMLButtonElement>(null);
  const dialog = useRef<HTMLDialogElement>(null);
  const opener = useRef<HTMLElement | null>(null);
  const closeReview = () => {
    setSelected(null);
    const target = opener.current;
    window.setTimeout(() => { if (target?.isConnected) target.focus(); }, 0);
  };
  useEffect(() => {
    if (selected) { dialog.current?.showModal(); closeButton.current?.focus(); }
    else dialog.current?.close();
  }, [selected]);
  const [previousSite, setPreviousSite] = useState(currentSite);
  if (previousSite !== currentSite) {
    setPreviousSite(currentSite);
    setSelected(null);
    setPage(0);
  }
  const decide = async () => {
    if (!selected) return;
    if (decision === 'REJECT' && !reason.trim()) { addToast('warning', '打回时必须填写理由'); return; }
    let scheduled: string | undefined;
    if (decision === 'APPROVE' && publishAt) {
      const date = new Date(publishAt);
      if (Number.isNaN(date.getTime())) { addToast('warning', '预约时间无效'); return; }
      scheduled = date.toISOString();
    }
    try {
      await reviewTopic({ siteCode: currentSite, topicId: selected.id, payload: { expectedVersion: selected.version, decision, reason: decision === 'REJECT' ? reason.trim() : undefined, publishAt: scheduled } }).unwrap();
      addToast('success', decision === 'APPROVE' ? scheduled ? '审核通过，预约发布已登记' : '审核通过，专题已发布' : '专题已打回修改');
      closeReview();
    } catch (error) {
      addToast('error', isApiError(error) && error.status === 409 ? '版本已变化，请关闭后重新打开' : errorMessage(error, '审核失败'));
    }
  };
  const selfReview = selected !== null && (selected.authorId === identity?.staffAccountId || selected.submittedBy === identity?.staffAccountId);
  const canDecide = decision === 'APPROVE' ? hasPermission('topic:approve') : hasPermission('topic:reject');
  return <div className="space-y-[var(--spacing-20)]"><ToastContainer toasts={toasts} onDismiss={dismissToast} /><PageHeader title="专题审核" description="审阅已保存的专题 Revision；审核人和内容负责人、提交者必须不同。" />
    <section className="rounded-lg border border-border-subtle bg-surface">{queue.isFetching && !queue.currentData ? <p className="p-[var(--spacing-24)]">正在加载待审专题</p> : queue.error ? <p className="p-[var(--spacing-24)] text-danger" role="alert">{errorMessage(queue.error, '待审队列读取失败')}</p> : !queue.currentData?.items.length ? <p className="p-[var(--spacing-24)] text-ink-secondary">当前没有待审专题</p> : <ul>{queue.currentData.items.map(topic => <li key={topic.id} className="flex flex-col gap-[var(--spacing-12)] border-b border-border-subtle p-[var(--spacing-16)] last:border-0 sm:flex-row sm:items-center"><div className="min-w-0 flex-1"><Link to={`/topics/${topic.id}/edit`} className="font-medium text-accent">{topic.title}</Link><p className="mt-[var(--spacing-4)] text-xs text-ink-tertiary">/{topic.slug} · v{topic.version} · 提交于 {topic.submittedAt ? formatDateTime(topic.submittedAt) : '未知时间'}</p><p className="mt-[var(--spacing-8)] text-sm">{topic.submissionNote || '未填写提交说明'}</p>{topic.authorId === identity?.staffAccountId || topic.submittedBy === identity?.staffAccountId ? <p className="mt-[var(--spacing-8)] text-xs text-warning">本人负责或提交，不可审核</p> : null}</div><Button onClick={event => { opener.current = event.currentTarget; setSelected(topic); setDecision('APPROVE'); setReason(''); setPublishAt(''); }}>打开审核</Button></li>)}</ul>}</section>
    {queue.currentData && queue.currentData.totalPages > 1 ? <nav className="flex justify-between"><Button variant="secondary" disabled={page === 0} onClick={() => setPage(value => value - 1)}>上一页</Button><Button variant="secondary" disabled={page >= queue.currentData.totalPages - 1} onClick={() => setPage(value => value + 1)}>下一页</Button></nav> : null}
    <dialog ref={dialog} className="m-0 ml-auto h-dvh max-h-dvh w-full max-w-5xl border-l border-border-subtle bg-surface p-0 text-ink" aria-label="专题审核详情" onCancel={event => { event.preventDefault(); closeReview(); }} onClick={event => { if (event.target === dialog.current) closeReview(); }}><div className="flex h-full flex-col"><header className="flex items-center justify-between border-b border-border-subtle p-[var(--spacing-16)]"><h2 className="text-lg font-semibold">{selected?.title}</h2><Button ref={closeButton} variant="secondary" size="sm" onClick={closeReview}>关闭审核</Button></header>{selected ? <TopicReviewDetail key={selected.id} siteCode={currentSite} topic={selected} /> : null}<footer className="space-y-[var(--spacing-12)] border-t border-border-subtle bg-raised p-[var(--spacing-16)]"><div className="flex flex-wrap gap-[var(--spacing-16)]"><label><input type="radio" name="topic-decision" checked={decision === 'APPROVE'} onChange={() => setDecision('APPROVE')} /> 通过</label><label><input type="radio" name="topic-decision" checked={decision === 'REJECT'} onChange={() => setDecision('REJECT')} /> 打回</label></div>{decision === 'REJECT' ? <label className="block text-sm">打回理由<Textarea required value={reason} onChange={event => setReason(event.target.value)} /></label> : <label className="block text-sm">留空立即发布，或选择 UTC 预约时间（本地输入将转换为 UTC）<Input type="datetime-local" value={publishAt} onChange={event => setPublishAt(event.target.value)} /></label>}{selfReview ? <p className="text-sm text-danger" role="alert">你是本专题负责人或本次提交者，系统禁止自审。</p> : null}<Button variant={decision === 'REJECT' ? 'danger' : 'primary'} disabled={selfReview || !canDecide} loading={isLoading} onClick={() => { void decide(); }}>{decision === 'APPROVE' ? publishAt ? '确认通过并预约发布' : '确认通过并立即发布' : '确认打回'}</Button></footer></div></dialog>
  </div>;
}

function TopicReviewDetail({ siteCode, topic }: { siteCode: string; topic: AdminTopic }) {
  const ref = { siteCode, topicId: topic.id };
  const preview = useGetTopicPreviewQuery(ref);
  const diff = useGetTopicDiffQuery(ref);
  const records = useGetTopicRecordsQuery(ref);
  const [previewWidth, setPreviewWidth] = useState('100%');
  return <div className="min-h-0 flex-1 overflow-y-auto p-[var(--spacing-16)]">
    <section aria-label="线上差异" className="mb-[var(--spacing-20)] rounded-lg border border-border-subtle p-[var(--spacing-12)] text-sm">{diff.currentData ? <>
      <p>标题变化：{diff.currentData.titleChanged ? '是' : '否'} · SEO 变化：{diff.currentData.seoChanged ? '是' : '否'}</p>
      <p className="mt-[var(--spacing-8)]">区块数：线上 {diff.currentData.sectionCountBefore} → 待审 {diff.currentData.sectionCountAfter}</p>
      <p className="mt-[var(--spacing-8)] break-all">Section 顺序：{diff.currentData.sectionOrderBefore.join(' → ') || '无'} → {diff.currentData.sectionOrderAfter.join(' → ') || '无'}</p>
      {diff.currentData.blocks.length ? <ul className="mt-[var(--spacing-8)] space-y-[var(--spacing-4)]">{diff.currentData.blocks.map(block => <li key={block.key}>{block.position} · {block.type} · {blockChangeLabels[block.change]}</li>)}</ul> : null}
    </> : <p>{diff.error ? errorMessage(diff.error, '差异读取失败') : '正在读取线上差异'}</p>}</section>
    {topic.warnings.length ? <div className="mb-[var(--spacing-20)] rounded-lg border border-warning-border bg-warning-surface p-[var(--spacing-12)] text-sm text-warning-ink" role="alert" aria-label="引用内容警告"><strong>引用内容警告</strong><ul className="mt-[var(--spacing-8)]">{topic.warnings.map((warning, index) => <li key={`${warning.code}:${warning.referenceId ?? index}`}>{warningText(warning)}</li>)}</ul></div> : null}
    <div className="mb-[var(--spacing-12)] flex flex-wrap items-end justify-between gap-[var(--spacing-12)]"><p className="text-xs text-ink-tertiary">引用内容以实时公开状态为准</p><label className="text-sm">审核预览宽度<select className="ml-[var(--spacing-8)] min-h-[var(--input-height-md)] rounded-md border border-border-input bg-input px-[var(--input-padding-x)] text-ink" value={previewWidth} onChange={event => setPreviewWidth(event.target.value)}><option value="100%">桌面</option><option value="375px">手机（375px）</option></select></label></div>
    <section aria-label="待审内容预览" data-preview-width={previewWidth} className="mx-auto max-w-full overflow-x-auto" style={{ width: previewWidth }}>{preview.currentData ? <TopicRenderer topic={preview.currentData} LinkComponent={({ href, children, ...rest }) => <Link to={href} {...rest}>{children}</Link>} /> : <p>{preview.error ? errorMessage(preview.error, '预览读取失败') : '正在组装待审内容'}</p>}</section>
    <section className="mt-[var(--spacing-20)]" aria-label="审核留痕"><h3 className="mb-[var(--spacing-12)] font-semibold">只增不改的操作留痕</h3><ol>{records.currentData?.map(record => <li key={record.id} className="mb-[var(--spacing-8)] rounded-md bg-raised p-[var(--spacing-12)] text-sm"><strong>{record.conclusion}</strong> · 操作人 #{record.actorId} · {record.createdAt ? formatDateTime(record.createdAt) : '未知时间'}{record.reason ? <p className="mt-[var(--spacing-4)]">理由：{record.reason}</p> : null}</li>)}</ol></section>
  </div>;
}

const blockChangeLabels: Record<TopicBlockChange, string> = {
  ADDED: '新增', REMOVED: '删除', MOVED: '位置已变化', CONTENT_AND_REFERENCES: '内容或引用已变化',
};

function warningText(warning: TopicWarning) {
  if (warning.message) return warning.message;
  if (warning.code === 'MEDIA_NOT_FOUND') return `媒体引用 #${warning.referenceId} 不存在或已停用`;
  if (warning.code === 'ARTICLE_NOT_FOUND') return `文章引用 #${warning.referenceId} 不存在或已删除`;
  if (warning.code === 'ARTICLE_NOT_PUBLISHED') return `文章引用 #${warning.referenceId} 尚未上线，公开页暂时不会显示`;
  return warning.code;
}
