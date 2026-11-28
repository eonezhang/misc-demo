package cn.tripcrm.cms.server.homepage.infrastructure.persistence;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayout;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class, uses = HomepageLayoutCodec.class)
public interface HomepageLayoutPersistenceMapper {

	@Mapping(target = "layoutJson", source = "modules")
	HomepageLayoutEntity toEntity(HomepageLayout layout);

	@Mapping(target = "modules", source = "layoutJson")
	HomepageLayout toDomain(HomepageLayoutEntity entity);
}
