import React from 'react';

interface StatusBadgeProps {
  publicationState?: 'NOT_PUBLISHED' | 'PUBLISHED' | 'WITHDRAWN';
  reviewState?: 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';
  publishAt?: string | null;
  pendingPublishAt?: string | null;
  pendingRevisionReviewState?: 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED' | null;
  hasUnpublishedChanges?: boolean;
}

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
    <div className="inline-flex items-center gap-1.5 flex-wrap">
      {/* 线上事实状态 */}
      {publicationState && (
        <span
          className={`inline-flex items-center text-[10px] font-bold px-2 py-0.5 rounded-full border ${
            publicationState === 'PUBLISHED'
              ? 'bg-[#edf7ee] text-[#2e6b36] border-[#cbe8ce]'
              : publicationState === 'WITHDRAWN'
              ? 'bg-[#fdf0f0] text-[#a83232] border-[#f8d2d2]'
              : 'bg-[#f4f6f3] text-[#718076] border-[#e0e7df]'
          }`}
        >
          ● {publicationState === 'PUBLISHED' ? '线上已发布' : publicationState === 'WITHDRAWN' ? '线上已撤回' : '未上线'}
        </span>
      )}

      {/* 内容审核状态 */}
      {effectiveReviewState && (
        <span
          className={`inline-flex items-center text-[10px] font-bold px-2 py-0.5 rounded-full border ${
            effectiveReviewState === 'APPROVED'
              ? effectivePublishAt
                ? 'bg-[#fdf7ea] text-[#9c6a1e] border-[#fae5be]'
                : 'bg-[#eef5eb] text-[#3b6643] border-[#d4e6cf]'
              : effectiveReviewState === 'IN_REVIEW'
              ? 'bg-[#eff6ff] text-[#2b5aa0] border-[#cfe0f9]'
              : effectiveReviewState === 'REJECTED'
              ? 'bg-[#fff5f5] text-[#b33939] border-[#fed7d7]'
              : 'bg-[#f6f8f5] text-[#6d7c71] border-[#e2e8df]'
          }`}
        >
          {effectiveReviewState === 'APPROVED'
            ? effectivePublishAt
              ? `预约发布 (${new Date(effectivePublishAt).toLocaleDateString()})`
              : '审核通过'
            : effectiveReviewState === 'IN_REVIEW'
            ? '待审核 ◷'
            : effectiveReviewState === 'REJECTED'
            ? '审核打回 ✕'
            : '草稿'}
        </span>
      )}

      {hasUnpublishedChanges && (
        <span className="inline-flex items-center text-[10px] font-bold px-2 py-0.5 rounded-full border bg-amber-50 text-amber-700 border-amber-200">
          有未发布修改
        </span>
      )}
    </div>
  );
};
