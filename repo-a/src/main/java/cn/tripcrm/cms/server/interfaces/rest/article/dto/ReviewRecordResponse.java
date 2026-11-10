package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import cn.tripcrm.cms.server.application.article.ReviewRecordView;

import java.time.Instant;

/** 一条审核留痕：审核人、时间、结论、理由与提交说明；没有更新与删除的表示。 */
public record ReviewRecordResponse(long id, long reviewerId, String reviewerName, String conclusion,
		String reason, String submissionNote, Instant reviewedAt) {

	public static ReviewRecordResponse of(ReviewRecordView view) {
		return new ReviewRecordResponse(view.id(), view.reviewerId(), view.reviewerName(),
				view.conclusion(), view.reason(), view.submissionNote(), view.reviewedAt());
	}
}
