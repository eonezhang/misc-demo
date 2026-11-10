package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.application.ReviewRecordView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** 一条审核留痕：审核人、时间、结论、理由与提交说明；没有更新与删除的表示。 */
@Schema(description = "文章审核历史留痕记录")
public record ReviewRecordResponse(
		@Schema(description = "审核记录 ID", example = "5001")
		long id,
		@Schema(description = "审核人员工 ID", example = "1002")
		long reviewerId,
		@Schema(description = "审核人用户名", example = "editor_li")
		String reviewerName,
		@Schema(description = "审核结论（APPROVE、REJECT 或 WITHDRAW）", example = "APPROVE")
		String conclusion,
		@Schema(description = "打回或撤回说明理由")
		String reason,
		@Schema(description = "作者提审时附带的说明备注")
		String submissionNote,
		@Schema(description = "审核裁决时间 (UTC)")
		Instant reviewedAt) {

	public static ReviewRecordResponse of(ReviewRecordView view) {
		return new ReviewRecordResponse(view.id(), view.reviewerId(), view.reviewerName(),
				view.conclusion(), view.reason(), view.submissionNote(), view.reviewedAt());
	}
}
