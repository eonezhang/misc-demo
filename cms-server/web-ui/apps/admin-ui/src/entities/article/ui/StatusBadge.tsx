import React from 'react';
import { formatDate } from '../../../shared/lib';

type ReviewState = 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';

interface StatusBadgeProps {
  publicationState?: 'NOT_PUBLISHED' | 'PUBLISHED' | 'WITHDRAWN';
  reviewState?: ReviewState;
  publishAt?: string | null;
  pendingPublishAt?: string | null;
  pendingRevisionReviewState?: ReviewState | null;
  hasUnpublishedChanges?: boolean;
}

// 校对色点：稿件状态的唯一视觉标记
type Tone = 'live' | 'review' | 'scheduled' | 'draft' | 'rejected';

const DOT: Record<Tone, string> = {
  live: 'bg-status-live',
  review: 'bg-status-review',
  scheduled: 'bg-status-scheduled',
  draft: 'bg-status-draft',
  rejected: 'bg-status-rejected',
};

const MARK: Record<Tone, string> = {
  live: 'bg-success-surface text-success-ink',
  review: 'bg-info-surface text-info-ink',
  scheduled: 'bg-info-surface text-info-ink',
  draft: 'bg-warning-surface text-warning-ink',
  rejected: 'bg-danger-surface text-danger-ink',
};

export const StatusDot: React.FC<{ tone: Tone; className?: string }> = ({ tone, className = '' }) => (
  <span aria-hidden="true" className={`inline-block size-[var(--spacing-6)] shrink-0 rounded-circle ${DOT[tone]} ${className}`} />
);

const Mark: React.FC<{ tone: Tone; children: React.ReactNode }> = ({ tone, children }) => (
  <span className={`inline-flex shrink-0 items-center gap-[var(--spacing-6)] whitespace-nowrap rounded-pill px-[var(--spacing-10)] py-[var(--spacing-4)] text-xs font-semibold ${MARK[tone]}`}>
    <StatusDot tone={tone} />
    {children}
  </span>
);

export const StatusBadge: React.FC<StatusBadgeProps> = ({
  publicationState,
  reviewState,
  publishAt,
  pendingPublishAt,
  pendingRevisionReviewState,
  hasUnpublishedChanges,
}) => {
  const effectiveReviewState = pendingRevisionReviewState ?? reviewState;
  const effectivePublishAt = pendingPublishAt ?? publishAt;

  return (
    <span className="inline-flex items-center gap-[var(--spacing-6)] flex-wrap">
      {/* 线上事实状态 */}
      {publicationState === 'PUBLISHED' && <Mark tone="live">已上线</Mark>}
      {publicationState === 'WITHDRAWN' && <Mark tone="rejected">已撤回</Mark>}
      {publicationState === 'NOT_PUBLISHED' && <Mark tone="draft">未上线</Mark>}

      {/* 内容审核状态 */}
      {effectiveReviewState === 'APPROVED' &&
        (effectivePublishAt ? (
          <Mark tone="scheduled">预约 {formatDate(effectivePublishAt)}</Mark>
        ) : (
          <Mark tone="live">审核通过</Mark>
        ))}
      {effectiveReviewState === 'IN_REVIEW' && <Mark tone="review">待审核</Mark>}
      {effectiveReviewState === 'REJECTED' && <Mark tone="rejected">已打回</Mark>}
      {effectiveReviewState === 'DRAFT' && <Mark tone="draft">草稿</Mark>}

      {hasUnpublishedChanges && <span className="text-xs text-warning whitespace-nowrap">有未发布修改</span>}
    </span>
  );
};
