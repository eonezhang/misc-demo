package cn.tripcrm.cms.server.staff.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 平台审计日志分页查询参数。 */
public record AuditLogQueryParams(
		@Schema(description = "页码（从 0 开始）", example = "0", defaultValue = "0")
		@Min(value = 0, message = "{validation.PAGE_OUT_OF_RANGE}")
		Integer page,
		@Schema(description = "每页大小（1-100）", example = "20", defaultValue = "20")
		@Min(value = 1, message = "{validation.SIZE_OUT_OF_RANGE}")
		@Max(value = 100, message = "{validation.SIZE_OUT_OF_RANGE}")
		Integer size) {

	public AuditLogQueryParams {
		page = page == null ? 0 : page;
		size = size == null ? 20 : size;
	}
}
