import React, { useState } from 'react';
import {
  ArticleDiffPanel,
  StatusDot,
  type AccessPolicy,
  type AdminArticle,
  type ArticleDiff,
  type ReviewRecord,
  type ReviewState,
} from '@/entities/article';
import { formatDateTime } from '@/shared/lib';
import { PageHeader, ToastContainer, ui, type ToastMessage } from '@/shared/ui';
import { INITIAL_REVIEW_DECISION_FORM, type ReviewDecisionForm } from '../model/reviewDecision';
import { Calendar, CheckCircle2, Clock3, FileStack, History, ShieldAlert, UserRoundX, X } from 'lucide-react';

interface ReviewQueueViewProps {
  queue: AdminArticle[];
  total: number;
  loading: boolean;
  currentStaffId: number | null;
  selectedArticle: AdminArticle | null;
  reviewRecords: ReviewRecord[];
  articleDiff: ArticleDiff | null;
  diffLoading: boolean;
  diffError: string | null;
  submitting: boolean;
  toasts: ToastMessage[];
  onDismissToast: (id: string) => void;
  onOpenReview: (article: AdminArticle) => void;
  onCloseReview: () => void;
  onDecide: (form: ReviewDecisionForm) => void;
}

const publicationTypeLabel = (type: string) =>
  type === 'INITIAL_PUBLICATION' ? '首次发布' : type === 'CONTENT_UPDATE' ? '线上内容更新' : '重新发布';

const ACCESS_POLICY_LABEL: Record<AccessPolicy, string> = {
  FREE: '免费开放阅读',
  SUBSCRIBED: '需读者订阅授权',
};

const REVIEW_STATE_LABEL: Record<ReviewState, string> = {
  DRAFT: '草稿',
  IN_REVIEW: '待审核',
  REJECTED: '已打回',
  APPROVED: '审核通过',
};

const conclusionLabel = (conclusion: string) =>
  conclusion === 'APPROVE' ? '通过' : conclusion === 'REJECT' ? '打回' : conclusion;

const sectionHeading = 'flex items-center justify-between gap-[var(--spacing-16)] border-b border-line pb-[var(--spacing-8)]';
const sectionTitle = 'text-sm font-medium text-fg';
const metaLabel = 'block text-meta text-fg-3';
const proseBox = 'article-prose rounded-xl border border-line p-[var(--spacing-20)] text-sm leading-relaxed max-h-[calc(var(--spacing)*320)] overflow-y-auto';
const radioLabel = 'flex items-center gap-[var(--spacing-8)] cursor-pointer text-fg';

export const ReviewQueueView: React.FC<ReviewQueueViewProps> = ({
  queue,
  total,
  loading,
  currentStaffId,
  selectedArticle,
  reviewRecords,
  articleDiff,
  diffLoading,
  diffError,
  submitting,
  toasts,
  onDismissToast,
  onOpenReview,
  onCloseReview,
  onDecide,
}) => {
  // 裁决表单
  const [decision, setDecision] = useState<ReviewDecisionForm['decision']>(INITIAL_REVIEW_DECISION_FORM.decision);
  const [rejectReason, setRejectReason] = useState(INITIAL_REVIEW_DECISION_FORM.rejectReason);
  const [scheduleMode, setScheduleMode] = useState<ReviewDecisionForm['scheduleMode']>(INITIAL_REVIEW_DECISION_FORM.scheduleMode);
  const [publishAtDate, setPublishAtDate] = useState(INITIAL_REVIEW_DECISION_FORM.publishAtDate);

  // 打开审核抽屉
  const handleOpenReview = (art: AdminArticle) => {
    setDecision(INITIAL_REVIEW_DECISION_FORM.decision);
    setRejectReason(INITIAL_REVIEW_DECISION_FORM.rejectReason);
    setScheduleMode(INITIAL_REVIEW_DECISION_FORM.scheduleMode);
    setPublishAtDate(INITIAL_REVIEW_DECISION_FORM.publishAtDate);
    onOpenReview(art);
  };

  // 提交审核裁决
  const handleExecuteDecision = (e: React.FormEvent) => {
    e.preventDefault();
    onDecide({ decision, rejectReason, scheduleMode, publishAtDate });
  };

  const isSelfAudit = selectedArticle && currentStaffId != null && currentStaffId === selectedArticle.authorId;
  const revisionVersion = selectedArticle
    ? `v${selectedArticle.activeRevision ? selectedArticle.activeRevision.version : selectedArticle.version}`
    : '';
  const revisionReviewState = selectedArticle
    ? selectedArticle.activeRevision?.reviewState || selectedArticle.reviewState
    : undefined;
  const selfSubmittedCount = queue.filter(item => currentStaffId != null && currentStaffId === item.authorId).length;
  const reviewableCount = Math.max(0, queue.length - selfSubmittedCount);
  const reviewStats = [
    { label: '待审核', value: total, detail: '等待处理的全部稿件', icon: Clock3, tone: 'bg-aux-blue text-aux-blue-ink' },
    { label: '当前页', value: queue.length, detail: '本次加载的任务', icon: FileStack, tone: 'bg-aux-pink text-aux-pink-ink' },
    { label: '本人提交', value: selfSubmittedCount, detail: '不得审核自己的稿件', icon: UserRoundX, tone: 'bg-aux-apricot text-aux-apricot-ink' },
    { label: '可处理', value: reviewableCount, detail: '当前页可独立审校', icon: CheckCircle2, tone: 'bg-aux-mint text-aux-mint-ink' },
  ];

  return (
    <div className="space-y-[var(--spacing-24)]">
      <ToastContainer toasts={toasts} onDismiss={onDismissToast} />

      <div>
        <p className="mb-[var(--spacing-6)] text-xs font-bold text-accent">内容管理</p>
        <PageHeader title="文章审核" description="审阅待发布内容，记录审核裁决并通过或驳回作者提交的文章。" />
      </div>

      <section className="grid grid-cols-1 gap-[var(--spacing-14)] sm:grid-cols-2 xl:grid-cols-4" aria-label="审核概览">
        {reviewStats.map(stat => (
          <div key={stat.label} className={`${ui.card} p-[var(--spacing-20)]`}>
            <span className={`grid size-[var(--spacing-40)] place-items-center rounded-md ${stat.tone}`}>
              <stat.icon className="size-[var(--icon-size-md)]" strokeWidth={1.8} aria-hidden="true" />
            </span>
            <p className="mt-[var(--spacing-14)] text-sm text-ink-tertiary">{stat.label}</p>
            <strong className="mt-[var(--spacing-4)] block text-[calc(var(--spacing)*30)] font-semibold leading-none text-ink tabular-nums">{loading ? '—' : stat.value}</strong>
            <p className="mt-[var(--spacing-8)] text-xs text-ink-tertiary">{stat.detail}</p>
          </div>
        ))}
      </section>

      {/* 待审队列列表 */}
      <section className={`${ui.card} overflow-hidden`}>
        <div className={ui.cardHeader}>
          <h2 className={ui.cardTitle}>
            待处理任务 <span className="font-sans text-sm font-normal text-fg-3 tabular-nums">{total} 项</span>
          </h2>
          <span className={ui.hint}>不能审核本人提交的稿件，审核通过即发布</span>
        </div>

        {loading ? (
          <div className={ui.empty}>正在加载待审任务</div>
        ) : queue.length === 0 ? (
          <div className={ui.empty}>
            <p className="text-fg-2">当前没有待审核的文章</p>
            <p className="mt-[var(--spacing-4)] text-meta">所有提交的稿件均已审核处理完毕</p>
          </div>
        ) : (
          <ul>
            {queue.map(item => {
              const isMine = currentStaffId != null && currentStaffId === item.authorId;
              return (
                <li
                  key={item.id}
                  className="flex flex-col gap-[var(--spacing-14)] border-b border-border-subtle px-[var(--spacing-20)] py-[var(--spacing-16)] transition-colors duration-150 last:border-b-0 hover:bg-surface-hover sm:flex-row sm:items-center"
                >
                  {item.coverMediaUrl ? (
                    <img src={item.coverMediaUrl} alt="" loading="lazy" width={104} height={76} className="h-[56px] w-[72px] shrink-0 rounded-md border border-border-subtle object-cover sm:h-[76px] sm:w-[104px]" />
                  ) : (
                    <span className="grid h-[56px] w-[72px] shrink-0 place-items-center rounded-md border border-border-subtle bg-sunken sm:h-[76px] sm:w-[104px]" aria-hidden="true">
                      <FileStack className="size-[var(--icon-size-lg)] text-ink-tertiary" strokeWidth={1.5} />
                    </span>
                  )}
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-[var(--spacing-8)] flex-wrap">
                      <span className="text-sm font-medium text-fg">{item.title}</span>
                      <span className={`${ui.tag} gap-[var(--spacing-6)]`}>
                        <StatusDot tone="review" />
                        待审核
                      </span>
                      {item.publicationType && <span className={ui.tag}>{publicationTypeLabel(item.publicationType)}</span>}
                      {isMine && (
                        <span className="inline-flex items-center h-[var(--spacing-24)] px-[var(--spacing-8)] rounded-md bg-warning-soft text-xs text-warning whitespace-nowrap">
                          本人提交，不可自审
                        </span>
                      )}
                    </div>

                    <div className="mt-[var(--spacing-4)] text-meta text-fg-2 line-clamp-1">{item.summary || '无摘要导语'}</div>

                    <div className="mt-[var(--spacing-8)] flex flex-wrap items-center gap-x-[var(--spacing-16)] gap-y-[var(--spacing-4)] text-meta text-fg-3">
                      <span>作者 {item.authorUsername}</span>
                      <span>栏目 {item.columnName || item.columnId}</span>
                      <span>
                        最后更新 <span className="tabular-nums">{formatDateTime(item.updatedAt)}</span>
                      </span>
                    </div>
                  </div>

                  <button type="button" onClick={() => handleOpenReview(item)} className={`${ui.btnPrimary} shrink-0`}>
                    开始审校
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </section>

      {/* 审校详情与裁决抽屉 */}
      {selectedArticle && (
        <div className="fixed inset-0 z-50 flex items-stretch justify-end bg-fg/30">
          <div className="bg-surface w-full max-w-3xl h-full flex flex-col border-l border-line shadow-[0_8px_24px_rgba(0,0,0,0.08)] overflow-hidden">
            {/* 抽屉头部 */}
            <div className="px-[var(--spacing-24)] py-[var(--spacing-16)] border-b border-line flex items-center justify-between gap-[var(--spacing-16)]">
              <div className="min-w-0">
                <p className={ui.hint}>审校裁决</p>
                <h3 className="mt-[var(--spacing-2)] font-serif text-lg font-semibold text-fg truncate">{selectedArticle.title}</h3>
              </div>
              <button
                type="button"
                onClick={onCloseReview}
                aria-label="关闭"
                className={`${ui.btnGhost} ${ui.icon} shrink-0`}
              >
                <X className="w-[18px] h-[18px]" strokeWidth={1.5} />
              </button>
            </div>

            {/* 抽屉滚动内容 */}
            <div className="flex-1 overflow-y-auto px-[var(--spacing-24)] py-[var(--spacing-24)] space-y-[var(--spacing-24)]">
              {/* 自审自批警示 */}
              {isSelfAudit && (
                <div className={ui.noticeWarning}>
                  <ShieldAlert className="w-[var(--spacing-16)] h-[var(--spacing-16)] shrink-0 mt-[var(--spacing-2)]" strokeWidth={1.5} />
                  <div>
                    <p className="font-medium">不能审核本人提交的稿件</p>
                    <p className="mt-[var(--spacing-2)]">
                      你是本文的作者（{selectedArticle.authorUsername}）。系统在领域层与安全层均禁止作者审核自己提交的内容，以确保审核独立性。
                    </p>
                  </div>
                </div>
              )}

              {/* 关键元数据 */}
              <dl className="grid grid-cols-2 sm:grid-cols-4 gap-[var(--spacing-16)] rounded-xl bg-raised p-[var(--spacing-16)] text-sm">
                <div>
                  <dt className={metaLabel}>作者账号</dt>
                  <dd className="mt-[var(--spacing-4)] font-mono text-fg">{selectedArticle.authorUsername}</dd>
                </div>
                <div>
                  <dt className={metaLabel}>所属栏目</dt>
                  <dd className="mt-[var(--spacing-4)] text-fg">{selectedArticle.columnName || '未分配'}</dd>
                </div>
                <div>
                  <dt className={metaLabel}>可见性策略</dt>
                  <dd className="mt-[var(--spacing-4)] text-fg">
                    {ACCESS_POLICY_LABEL[selectedArticle.accessPolicy] ?? selectedArticle.accessPolicy}
                  </dd>
                </div>
                <div>
                  <dt className={metaLabel}>乐观锁版本</dt>
                  <dd className="mt-[var(--spacing-4)] font-mono tabular-nums text-fg">v{selectedArticle.version}</dd>
                </div>
              </dl>

              {/* 线上版本与待审修订 */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-[var(--spacing-16)]">
                <div className="rounded-xl border border-line p-[var(--spacing-16)]">
                  <div className="flex items-center justify-between gap-[var(--spacing-8)]">
                    <span className={sectionTitle}>当前线上版本</span>
                    <span className={ui.mono}>
                      {selectedArticle.publishedVersion ? `v${selectedArticle.publishedVersion.version}` : '无线上基准'}
                    </span>
                  </div>
                  {selectedArticle.publishedVersion ? (
                    <div className="mt-[var(--spacing-8)] space-y-[var(--spacing-4)] text-meta text-fg-2">
                      <div className="text-sm text-fg line-clamp-2">{selectedArticle.publishedVersion.title}</div>
                      <div>发布状态：线上可见</div>
                      <div>最后修改：{selectedArticle.publishedVersion.lastModifiedBy || '—'}</div>
                    </div>
                  ) : (
                    <div className="mt-[var(--spacing-8)] text-meta text-fg-3">首次发布，所有内容均为新增</div>
                  )}
                </div>
                <div className="rounded-xl border border-forest/30 bg-forest-soft p-[var(--spacing-16)]">
                  <div className="flex items-center justify-between gap-[var(--spacing-8)]">
                    <span className="text-sm font-medium text-forest-deep">待审修订</span>
                    <span className="font-mono text-meta tabular-nums text-forest-deep">{revisionVersion}</span>
                  </div>
                  <div className="mt-[var(--spacing-8)] space-y-[var(--spacing-4)] text-meta text-fg-2">
                    <div className="text-sm text-fg line-clamp-2">{selectedArticle.activeRevision?.title || selectedArticle.title}</div>
                    <div>审核状态：{revisionReviewState ? REVIEW_STATE_LABEL[revisionReviewState] ?? revisionReviewState : '—'}</div>
                    <div>最后修改：{selectedArticle.activeRevision?.lastModifiedByUsername || selectedArticle.lastModifiedBy || '—'}</div>
                  </div>
                </div>
              </div>

              {/* 结构化版本差异 */}
              <section className="space-y-[var(--spacing-12)]">
                <div className={sectionHeading}>
                  <h4 className={sectionTitle}>线上版本与待审修订的结构化差异</h4>
                  <span className={ui.hint}>字段 / 标签 / Markdown 行</span>
                </div>
                <ArticleDiffPanel diff={articleDiff} loading={diffLoading} error={diffError} compact />
              </section>

              {/* 摘要导语 */}
              {selectedArticle.summary && (
                <section className="rounded-xl border border-line p-[var(--spacing-16)]">
                  <h4 className={metaLabel}>摘要</h4>
                  <p className="mt-[var(--spacing-4)] font-serif text-sm leading-relaxed text-fg-2">{selectedArticle.summary}</p>
                </section>
              )}

              {/* 线上版本与待审版本正文 */}
              <div className="grid grid-cols-1 gap-[var(--spacing-16)] xl:grid-cols-2">
                <section className="space-y-[var(--spacing-12)]">
                  <div className={sectionHeading}>
                    <h4 className={sectionTitle}>当前线上正文</h4>
                    {selectedArticle.publishedVersion && (
                      <span className={ui.mono}>v{selectedArticle.publishedVersion.version}</span>
                    )}
                  </div>
                  <div
                    className={`${proseBox} bg-raised`}
                    dangerouslySetInnerHTML={{ __html: selectedArticle.publishedVersion?.bodyHtml || '<p class="text-fg-3">暂无线上正文</p>' }}
                  />
                </section>
                <section className="space-y-[var(--spacing-12)]">
                  <div className={sectionHeading}>
                    <h4 className={sectionTitle}>待审修订正文</h4>
                    <span className={ui.mono}>{revisionVersion}</span>
                  </div>
                  <div
                    className={`${proseBox} bg-surface`}
                    dangerouslySetInnerHTML={{ __html: selectedArticle.activeRevision?.bodyHtml || selectedArticle.bodyHtml || '<p class="text-fg-3">正文无内容</p>' }}
                  />
                </section>
              </div>

              {/* 历史审核留痕时间线 */}
              {reviewRecords.length > 0 && (
                <section className="space-y-[var(--spacing-12)]">
                  <div className="flex items-center gap-[var(--spacing-8)]">
                    <History className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                    <h4 className={sectionTitle}>历史审核留痕</h4>
                    <span className={ui.hint}>只增不改</span>
                  </div>
                  <ol className="space-y-[var(--spacing-8)] pl-[var(--spacing-16)] border-l border-line">
                    {reviewRecords.map(rec => (
                      <li key={rec.id} className="rounded-lg bg-raised px-[var(--spacing-12)] py-[var(--spacing-8)] space-y-[var(--spacing-4)]">
                        <div className="flex items-center justify-between gap-[var(--spacing-16)]">
                          <span className="text-sm text-fg">
                            结论：
                            <span className={`font-medium ${rec.conclusion === 'APPROVE' ? 'text-forest-deep' : 'text-danger'}`}>
                              {conclusionLabel(rec.conclusion)}
                            </span>
                          </span>
                          <span className="text-meta text-fg-3 tabular-nums">{formatDateTime(rec.reviewedAt)}</span>
                        </div>
                        <div className="text-meta text-fg-2">
                          审核人 {rec.reviewerUsername}
                          {rec.revisionVersion != null && (
                            <>
                              {' · 修订 '}
                              <span className="font-mono tabular-nums">v{rec.revisionVersion}</span>
                            </>
                          )}
                          {rec.publicationType ? ` · ${publicationTypeLabel(rec.publicationType)}` : ''}
                        </div>
                        {rec.reason && <div className="text-meta text-danger">打回理由：{rec.reason}</div>}
                        {rec.submissionNote && <div className="text-meta text-fg-3">提交说明：{rec.submissionNote}</div>}
                      </li>
                    ))}
                  </ol>
                </section>
              )}
            </div>

            {/* 裁决表单与底部操作栏 */}
            <form onSubmit={handleExecuteDecision} className="px-[var(--spacing-24)] py-[var(--spacing-16)] border-t border-line bg-raised space-y-[var(--spacing-16)]">
              <div className="flex items-center gap-[var(--spacing-24)] text-sm">
                <label className={radioLabel}>
                  <input
                    type="radio"
                    name="decision"
                    value="APPROVE"
                    checked={decision === 'APPROVE'}
                    onChange={() => setDecision('APPROVE')}
                    className="accent-forest"
                  />
                  <span>通过</span>
                </label>

                <label className={radioLabel}>
                  <input
                    type="radio"
                    name="decision"
                    value="REJECT"
                    checked={decision === 'REJECT'}
                    onChange={() => setDecision('REJECT')}
                    className="accent-danger"
                  />
                  <span>打回修改</span>
                </label>
              </div>

              {/* 通过时的排期选项 */}
              {decision === 'APPROVE' ? (
                <div className="rounded-xl border border-line bg-surface p-[var(--spacing-16)] space-y-[var(--spacing-12)] text-sm">
                  <div className="flex items-center gap-[var(--spacing-24)]">
                    <label className={radioLabel}>
                      <input
                        type="radio"
                        name="schedule"
                        value="NOW"
                        checked={scheduleMode === 'NOW'}
                        onChange={() => setScheduleMode('NOW')}
                        className="accent-forest"
                      />
                      <span>立即发布上线</span>
                    </label>

                    <label className={radioLabel}>
                      <input
                        type="radio"
                        name="schedule"
                        value="SCHEDULED"
                        checked={scheduleMode === 'SCHEDULED'}
                        onChange={() => setScheduleMode('SCHEDULED')}
                        className="accent-forest"
                      />
                      <span>预约未来发布</span>
                    </label>
                  </div>

                  {scheduleMode === 'SCHEDULED' && (
                    <div className="flex flex-wrap items-center gap-[var(--spacing-8)]">
                      <Calendar className="w-[var(--spacing-16)] h-[var(--spacing-16)] text-fg-3" strokeWidth={1.5} />
                      <input
                        type="datetime-local"
                        required
                        aria-label="预约发布时间"
                        value={publishAtDate}
                        onChange={e => setPublishAtDate(e.target.value)}
                        className={`${ui.input} w-auto! tabular-nums`}
                      />
                      <span className={ui.hint}>可选范围：当前时间 2 分钟后至 90 天内</span>
                    </div>
                  )}
                </div>
              ) : (
                /* 打回时的理由输入 */
                <div>
                  <label htmlFor="review-reject-reason" className={ui.label}>
                    打回理由（必填，将通知作者）<span className="text-danger"> *</span>
                  </label>
                  <textarea
                    id="review-reject-reason"
                    rows={2}
                    required
                    placeholder="打回原因与修改建议"
                    value={rejectReason}
                    onChange={e => setRejectReason(e.target.value)}
                    className={ui.textarea}
                  />
                </div>
              )}

              <div className="flex items-center justify-end gap-[var(--spacing-8)]">
                <button type="button" onClick={onCloseReview} className={ui.btnSecondary}>
                  取消
                </button>

                <button
                  type="submit"
                  disabled={submitting || Boolean(isSelfAudit)}
                  className={decision === 'APPROVE' ? ui.btnPrimary : ui.btnDanger}
                >
                  {submitting
                    ? '处理中'
                    : decision === 'APPROVE'
                    ? scheduleMode === 'SCHEDULED'
                      ? '确认预约发布'
                      : '确认通过并立即发布'
                    : '确认打回稿件'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
