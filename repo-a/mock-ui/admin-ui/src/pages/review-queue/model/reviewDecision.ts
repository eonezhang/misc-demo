import type { ReviewDecisionPayload } from '../../../entities/article';
import { formatDateTime } from '../../../shared/lib';

export interface ReviewDecisionForm {
  decision: 'APPROVE' | 'REJECT';
  rejectReason: string;
  scheduleMode: 'NOW' | 'SCHEDULED';
  // datetime-local 输入值（本地时间）
  publishAtDate: string;
}

export const INITIAL_REVIEW_DECISION_FORM: ReviewDecisionForm = {
  decision: 'APPROVE',
  rejectReason: '',
  scheduleMode: 'NOW',
  publishAtDate: '',
};

export type ReviewDecisionResult =
  | { ok: false; warning: string }
  | { ok: true; payload: Omit<ReviewDecisionPayload, 'expectedVersion'>; successText: string };

export function toReviewDecision(form: ReviewDecisionForm): ReviewDecisionResult {
  const { decision, rejectReason, scheduleMode, publishAtDate } = form;

  if (decision === 'REJECT' && !rejectReason.trim()) {
    return { ok: false, warning: '打回稿件时必须填写打回理由' };
  }

  let isoUtcPublishAt: string | undefined = undefined;
  if (decision === 'APPROVE' && scheduleMode === 'SCHEDULED') {
    if (!publishAtDate) {
      return { ok: false, warning: '请选择预约发布的日期和时间' };
    }
    isoUtcPublishAt = new Date(publishAtDate).toISOString();
  }

  return {
    ok: true,
    payload: {
      decision,
      reason: decision === 'REJECT' ? rejectReason.trim() : undefined,
      publishAt: isoUtcPublishAt,
    },
    successText:
      decision === 'APPROVE'
        ? scheduleMode === 'SCHEDULED'
          ? `已通过审核，文章将于 ${formatDateTime(publishAtDate)} 预约上线`
          : '审核通过，文章已立即发布上线'
        : '已打回稿件，理由已反馈给作者',
  };
}
