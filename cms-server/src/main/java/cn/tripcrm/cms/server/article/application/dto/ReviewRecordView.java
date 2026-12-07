package cn.tripcrm.cms.server.article.application.dto;

import java.time.Instant;

/** 审核留痕的读模型：审核人、时间、结论、理由与那次提交的说明。 */
public record ReviewRecordView(long id, long reviewerId, String reviewerName, String conclusion,
		String reason, String submissionNote, Instant reviewedAt) {
}
