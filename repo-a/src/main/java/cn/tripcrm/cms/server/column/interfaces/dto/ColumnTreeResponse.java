package cn.tripcrm.cms.server.column.interfaces.dto;

import cn.tripcrm.cms.server.column.domain.ColumnTree;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 后台的完整栏目树：含停用栏目，前台看不见它们（导航是另一份投影）。 */
@Schema(description = "后台完整栏目树响应（包含已停用栏目）")
public record ColumnTreeResponse(
		@Schema(description = "顶级栏目节点列表")
		List<ColumnNodeResponse> items) {

	public static ColumnTreeResponse of(ColumnTree tree) {
		return new ColumnTreeResponse(tree.roots().stream().map(ColumnNodeResponse::of).toList());
	}
}
