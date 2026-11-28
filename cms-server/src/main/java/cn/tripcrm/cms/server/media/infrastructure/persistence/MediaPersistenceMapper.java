package cn.tripcrm.cms.server.media.infrastructure.persistence;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.media.domain.MediaAsset;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface MediaPersistenceMapper {

	@Mapping(target = "deletedAt", ignore = true)
	MediaAssetEntity toEntity(MediaAsset asset);

	MediaAsset toDomain(MediaAssetEntity entity);
}
