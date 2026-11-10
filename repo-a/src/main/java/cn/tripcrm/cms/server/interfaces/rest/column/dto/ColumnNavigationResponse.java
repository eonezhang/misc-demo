package cn.tripcrm.cms.server.interfaces.rest.column.dto;

import cn.tripcrm.cms.server.domain.column.ColumnTree;

import java.util.List;

/** 前台导航节点：只含 code、name 与子节点，树本身已按排序给出。 */
public record ColumnNavigationResponse(String code, String name, List<ColumnNavigationResponse> children) {

	public static List<ColumnNavigationResponse> ofAll(ColumnTree navigation) {
		return navigation.roots().stream().map(ColumnNavigationResponse::of).toList();
	}

	private static ColumnNavigationResponse of(ColumnTree.Node node) {
		return new ColumnNavigationResponse(node.code(), node.name(),
				node.children().stream().map(ColumnNavigationResponse::of).toList());
	}
}
