package cn.tripcrm.cms.server.tag.interfaces;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.tag.application.TagSnapshot;
import cn.tripcrm.cms.server.tag.application.TagVocabulary;
import cn.tripcrm.cms.server.tag.interfaces.dto.TagResponse;
import cn.tripcrm.cms.server.tag.interfaces.dto.TagVocabularyResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface TagWebMapper {

	@Mapping(target = "id", source = "tag.id")
	@Mapping(target = "name", source = "tag.name")
	@Mapping(target = "enabled", source = "tag.enabled")
	@Mapping(target = "version", source = "tag.version")
	TagResponse toResponse(TagSnapshot snapshot);

	TagVocabularyResponse toVocabularyResponse(TagVocabulary vocabulary);
}
