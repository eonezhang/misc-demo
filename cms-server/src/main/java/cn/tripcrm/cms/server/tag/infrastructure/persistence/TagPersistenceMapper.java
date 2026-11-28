package cn.tripcrm.cms.server.tag.infrastructure.persistence;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.tag.domain.Tag;
import org.mapstruct.Mapper;

@Mapper(config = CmsMapperConfig.class)
public interface TagPersistenceMapper {

	TagEntity toEntity(Tag tag);

	Tag toDomain(TagEntity entity);
}
