package cn.tripcrm.cms.server.interfaces.rest.column.dto;

import cn.tripcrm.cms.server.domain.column.ColumnTree;

import java.util.List;

/** 后台的完整栏目树：含停用栏目，前台看不见它们（导航是另一份投影）。 */
public record ColumnTreeResponse(List<ColumnNodeResponse> items) {

	public static ColumnTreeResponse of(ColumnTree tree) {
		return new ColumnTreeResponse(tree.roots().stream().map(ColumnNodeResponse::of).toList());
	}
}
