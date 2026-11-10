package cn.tripcrm.cms.server.column.interfaces.dto;

import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnTree;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 栏目节点：后台树与单个栏目响应共用同一形状。 */
@Schema(description = "栏目节点明细")
public record ColumnNodeResponse(
		@Schema(description = "栏目 ID", example = "101")
		Long id,
		@Schema(description = "栏目编码", example = "tech")
		String code,
		@Schema(description = "栏目名称", example = "技术前沿")
		String name,
		@Schema(description = "排序权重", example = "10")
		int sortOrder,
		@Schema(description = "是否启用", example = "true")
		boolean enabled,
		@Schema(description = "当前版本号（乐观锁，更新时作为 expectedVersion 提交）", example = "1")
		long version,
		@Schema(description = "子栏目节点列表")
		List<ColumnNodeResponse> children) {

	public static ColumnNodeResponse of(Column column) {
		return new ColumnNodeResponse(column.id(), column.code(), column.name(), column.sortOrder(),
				column.enabled(), column.version(), List.of());
	}

	public static ColumnNodeResponse of(ColumnTree.Node node) {
		return new ColumnNodeResponse(node.id(), node.code(), node.name(), node.sortOrder(), node.enabled(),
				node.version(), node.children().stream().map(ColumnNodeResponse::of).toList());
	}
}
