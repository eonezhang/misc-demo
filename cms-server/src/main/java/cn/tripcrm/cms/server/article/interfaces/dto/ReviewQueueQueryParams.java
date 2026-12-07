package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.query.ReviewQueueCriteria;
import cn.tripcrm.cms.server.article.domain.query.ReviewQueueSort;
import cn.tripcrm.cms.server.article.domain.value.ReviewState;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 审核队列分页检索查询参数。 */
public record ReviewQueueQueryParams(
		@Schema(description = "审核状态（DRAFT、IN_REVIEW、APPROVED、REJECTED）", example = "IN_REVIEW", defaultValue = "IN_REVIEW")
		@OneOf(values = {"DRAFT", "IN_REVIEW", "APPROVED", "REJECTED"}, ignoreCase = false,
				message = "{validation.UNKNOWN_STATUS}")
		String status,
		@Schema(description = "排序字段（支持 -submittedAt、submittedAt、-updatedAt、updatedAt、-createdAt、createdAt、-title、title）",
				example = "-submittedAt", defaultValue = "-submittedAt")
		@OneOf(values = {"submittedAt", "-submittedAt", "updatedAt", "-updatedAt", "createdAt", "-createdAt",
				"title", "-title"}, ignoreCase = false, message = "{validation.UNKNOWN_SORT}")
		String sort,
		@Schema(description = "页码（从 0 开始）", example = "0", defaultValue = "0")
		@Min(value = 0, message = "{validation.PAGE_OUT_OF_RANGE}")
		Integer page,
		@Schema(description = "每页大小（1-100）", example = "20", defaultValue = "20")
		@Min(value = 1, message = "{validation.SIZE_OUT_OF_RANGE}")
		@Max(value = 100, message = "{validation.SIZE_OUT_OF_RANGE}")
		Integer size) {

	public ReviewQueueQueryParams {
		status = status == null || status.isBlank() ? "IN_REVIEW" : status;
		sort = sort == null || sort.isBlank() ? "-submittedAt" : sort;
		page = page == null ? 0 : page;
		size = size == null ? 20 : size;
	}

	public ReviewQueueCriteria toCriteria() {
		String field = sort.startsWith("-") ? sort.substring(1) : sort;
		return new ReviewQueueCriteria(ReviewState.valueOf(status), ReviewQueueSort.byField(field).orElseThrow(),
				!sort.startsWith("-"));
	}
}
