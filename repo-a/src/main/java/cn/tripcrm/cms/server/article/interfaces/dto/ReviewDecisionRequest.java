package cn.tripcrm.cms.server.article.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 审核请求体：expectedVersion + 结论 + 可选的打回理由（打回时必填由领域裁定）
 * + 可选的预约发布时间（ISO-8601 带偏移的瞬时；认可时生效，窗口校验在领域内）。
 */
@Schema(description = "审核裁决请求")
public record ReviewDecisionRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本一致）", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
		Long expectedVersion,
		@Schema(description = "审核裁决结果：APPROVE（通过）或 REJECT（打回）", example = "APPROVE", requiredMode = Schema.RequiredMode.REQUIRED)
		String decision,
		@Schema(description = "打回理由（当 decision 为 REJECT 时必填）", example = "正文缺少关键参考来源，请补齐后重新提交")
		String reason,
		@Schema(description = "预约发布时间（ISO-8601 带时区偏移，如 2026-11-15T09:00:00+08:00；当 decision 为 APPROVE 时可选传入）", example = "2026-11-15T09:00:00+08:00")
		String publishAt) {
}
