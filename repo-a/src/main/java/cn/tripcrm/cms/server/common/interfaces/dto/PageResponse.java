package cn.tripcrm.cms.server.common.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 分页列表的统一响应形状（spec §API 契约）：页码从 0 起，total 是全部匹配数。 */
@Schema(description = "通用分页响应包装")
public record PageResponse<T>(
		@Schema(description = "当前页数据列表")
		List<T> items,
		@Schema(description = "符合条件的总记录数", example = "42")
		long total,
		@Schema(description = "当前页码（从 0 开始）", example = "0")
		int page,
		@Schema(description = "每页大小", example = "20")
		int size,
		@Schema(description = "总页数", example = "3")
		int totalPages) {

	public static <T> PageResponse<T> of(List<T> items, long total, int page, int size) {
		int totalPages = (int) ((total + size - 1) / size);
		return new PageResponse<>(items, total, page, size, totalPages);
	}
}
