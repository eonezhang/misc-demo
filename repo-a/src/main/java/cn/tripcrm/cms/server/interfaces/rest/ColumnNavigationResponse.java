package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.domain.column.ColumnTree;

import java.util.List;

/** 前台导航节点：只含 code、name 与子节点，树本身已按排序给出。 */
record ColumnNavigationResponse(String code, String name, List<ColumnNavigationResponse> children) {

	static List<ColumnNavigationResponse> ofAll(ColumnTree navigation) {
		return navigation.roots().stream().map(ColumnNavigationResponse::of).toList();
	}

	private static ColumnNavigationResponse of(ColumnTree.Node node) {
		return new ColumnNavigationResponse(node.code(), node.name(),
				node.children().stream().map(ColumnNavigationResponse::of).toList());
	}
}
