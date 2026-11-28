package cn.tripcrm.cms.server.column.interfaces;

import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnTree;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnNavigationResponse;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnNodeResponse;
import cn.tripcrm.cms.server.column.interfaces.dto.ColumnTreeResponse;
import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CmsMapperConfig.class)
public interface ColumnWebMapper {

	@Mapping(target = "children", expression = "java(java.util.List.of())")
	ColumnNodeResponse toNodeResponse(Column column);

	ColumnNodeResponse toNodeResponse(ColumnTree.Node node);

	@Mapping(target = "items", source = "roots")
	ColumnTreeResponse toTreeResponse(ColumnTree tree);

	ColumnNavigationResponse toNavigationResponse(ColumnTree.Node node);

	List<ColumnNavigationResponse> toNavigationResponses(List<ColumnTree.Node> nodes);
}
