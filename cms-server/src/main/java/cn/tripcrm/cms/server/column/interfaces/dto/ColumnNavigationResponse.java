package cn.tripcrm.cms.server.column.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 前台导航节点：只含 code、name 与子节点，树本身已按排序给出。 */
@Schema(description = "前台导航节点（仅包含已启用栏目并已排序）")
public record ColumnNavigationResponse(
		@Schema(description = "栏目编码", example = "tech")
		String code,
		@Schema(description = "栏目名称", example = "技术前沿")
		String name,
		@Schema(description = "子导航节点列表")
		List<ColumnNavigationResponse> children) {
}
