package cn.tripcrm.cms.server.media.interfaces;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.media.application.MediaAssetView;
import cn.tripcrm.cms.server.media.interfaces.dto.MediaResponse;
import org.mapstruct.Mapper;

@Mapper(config = CmsMapperConfig.class)
public interface MediaWebMapper {

	MediaResponse toResponse(MediaAssetView view);
}
