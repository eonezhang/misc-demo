package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.value.ReviewDecision;
import cn.tripcrm.cms.server.article.domain.value.ReviewReason;
import cn.tripcrm.cms.server.article.interfaces.validation.ValidReviewDecision;
import cn.tripcrm.cms.server.common.interfaces.validation.IsoInstant;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Locale;

/**
 * 审核请求体：expectedVersion + 结论 + 可选的打回理由（打回时必填）
 * + 可选的预约发布时间（ISO-8601 带偏移的瞬时；认可时生效，窗口校验在领域内）。
 */
@ValidReviewDecision
@Schema(description = "审核裁决请求")
public record ReviewDecisionRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本一致）", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "审核裁决结果：APPROVE（通过）或 REJECT（打回）", example = "APPROVE", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.UNKNOWN_DECISION}")
		@OneOf(values = {"APPROVE", "REJECT"}, message = "{validation.UNKNOWN_DECISION}")
		String decision,
		@Schema(description = "打回理由（当 decision 为 REJECT 时必填）", example = "正文缺少关键参考来源，请补齐后重新提交")
		String reason,
		@Schema(description = "预约发布时间（ISO-8601 带时区偏移，如 2026-11-15T09:00:00+08:00；当 decision 为 APPROVE 时可选传入）", example = "2026-11-15T09:00:00+08:00")
		@IsoInstant(requireOffset = true, message = "{validation.PUBLISH_AT_INVALID_FORMAT}")
		String publishAt) {

	public ReviewDecision toDecision() {
		return switch (decision.strip().toUpperCase(Locale.ROOT)) {
			case "APPROVE" -> new ReviewDecision.Approve(parsePublishAt(publishAt));
			case "REJECT" -> new ReviewDecision.Reject(new ReviewReason(reason));
			default -> throw new IllegalStateException("unexpected validated review decision: " + decision);
		};
	}

	private static Instant parsePublishAt(String raw) {
		return raw == null || raw.isBlank() ? null : OffsetDateTime.parse(raw.strip()).toInstant();
	}
}
