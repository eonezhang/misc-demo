package cn.tripcrm.cms.server.interfaces.rest.column.dto;

import cn.tripcrm.cms.server.domain.column.Column;
import cn.tripcrm.cms.server.domain.column.ColumnTree;

import java.util.List;

/** 栏目节点：后台树与单个栏目响应共用同一形状。 */
public record ColumnNodeResponse(Long id, String code, String name, int sortOrder, boolean enabled,
		long version, List<ColumnNodeResponse> children) {

	public static ColumnNodeResponse of(Column column) {
		return new ColumnNodeResponse(column.id(), column.code(), column.name(), column.sortOrder(),
				column.enabled(), column.version(), List.of());
	}

	public static ColumnNodeResponse of(ColumnTree.Node node) {
		return new ColumnNodeResponse(node.id(), node.code(), node.name(), node.sortOrder(), node.enabled(),
				node.version(), node.children().stream().map(ColumnNodeResponse::of).toList());
	}
}
