package cn.tripcrm.cms.server.column.infrastructure.persistence;

import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface ColumnPersistenceMapper {

	@Mapping(target = "columnCode", source = "code")
	ColumnEntity toEntity(Column column);

	@Mapping(target = "code", source = "columnCode")
	Column toDomain(ColumnEntity entity);
}
