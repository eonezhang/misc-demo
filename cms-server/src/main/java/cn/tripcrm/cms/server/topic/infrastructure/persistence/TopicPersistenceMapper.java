package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.topic.domain.PublishedTopicVersion;
import cn.tripcrm.cms.server.topic.domain.Topic;
import cn.tripcrm.cms.server.topic.domain.TopicReviewRecord;
import cn.tripcrm.cms.server.topic.domain.TopicRevision;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CmsMapperConfig.class, uses = TopicContentCodec.class)
public interface TopicPersistenceMapper {
	TopicEntity entity(Topic value);

	Topic topic(TopicEntity value);

	@Mapping(target = "topicId", source = "topicId")
	TopicRevisionEntity entity(TopicRevision value, Long topicId);

	TopicRevision revision(TopicRevisionEntity value);

	@Mapping(target = "supersededAt", ignore = true)
	PublishedTopicVersionEntity entity(PublishedTopicVersion value);

	PublishedTopicVersion published(PublishedTopicVersionEntity value);

	TopicReviewRecordEntity entity(TopicReviewRecord value);

	TopicReviewRecord record(TopicReviewRecordEntity value);
}
