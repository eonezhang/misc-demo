import React from 'react';

interface StatusBadgeProps {
  publicationState?: 'NOT_PUBLISHED' | 'PUBLISHED' | 'WITHDRAWN';
  reviewState?: 'DRAFT' | 'IN_REVIEW' | 'REJECTED' | 'APPROVED';
  publishAt?: string | null;
}

export const StatusBadge: React.FC<StatusBadgeProps> = ({
  publicationState,
  reviewState,
  publishAt,
}) => {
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
      {reviewState && (
        <span
          className={`inline-flex items-center text-[10px] font-bold px-2 py-0.5 rounded-full border ${
            reviewState === 'APPROVED'
              ? publishAt
                ? 'bg-[#fdf7ea] text-[#9c6a1e] border-[#fae5be]'
                : 'bg-[#eef5eb] text-[#3b6643] border-[#d4e6cf]'
              : reviewState === 'IN_REVIEW'
              ? 'bg-[#eff6ff] text-[#2b5aa0] border-[#cfe0f9]'
              : reviewState === 'REJECTED'
              ? 'bg-[#fff5f5] text-[#b33939] border-[#fed7d7]'
              : 'bg-[#f6f8f5] text-[#6d7c71] border-[#e2e8df]'
          }`}
        >
          {reviewState === 'APPROVED'
            ? publishAt
              ? `预约发布 (${new Date(publishAt).toLocaleDateString()})`
              : '审核通过'
            : reviewState === 'IN_REVIEW'
            ? '待审核 ◷'
            : reviewState === 'REJECTED'
            ? '审核打回 ✕'
            : '草稿'}
        </span>
      )}
    </div>
  );
};
