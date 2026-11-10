package cn.tripcrm.cms.server.interfaces.rest.common.dto;

import java.util.List;

/** 分页列表的统一响应形状（spec §API 契约）：页码从 0 起，total 是全部匹配数。 */
public record PageResponse<T>(List<T> items, long total, int page, int size, int totalPages) {

	public static <T> PageResponse<T> of(List<T> items, long total, int page, int size) {
		int totalPages = (int) ((total + size - 1) / size);
		return new PageResponse<>(items, total, page, size, totalPages);
	}
}
