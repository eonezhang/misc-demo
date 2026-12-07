package cn.tripcrm.cms.server.topic.interfaces;

import cn.tripcrm.cms.server.topic.application.TopicCommand;
import cn.tripcrm.cms.server.topic.application.TopicSnapshot;
import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class)
public interface TopicWebMapper {
	TopicCommand command(TopicRequests.Save request);
	@Mapping(target = "title", source = "content.title")
	@Mapping(target = "slug", source = "content.slug")
	@Mapping(target = "summary", source = "content.summary")
	@Mapping(target = "coverMediaId", source = "content.coverMediaId")
	@Mapping(target = "presentation", source = "content.presentation")
	@Mapping(target = "sections", source = "content.sections")
	@Mapping(target = "seo", source = "content.seo")
	TopicResponse response(TopicSnapshot snapshot);
}
