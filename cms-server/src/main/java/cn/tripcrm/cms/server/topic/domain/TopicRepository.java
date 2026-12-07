package cn.tripcrm.cms.server.topic.domain;

import java.util.List;

public interface TopicRepository {
	java.util.Optional<LoadedTopic> findInSite(Long siteId, Long topicId);
	LoadedTopic insert(Topic topic, TopicRevision revision);
	LoadedTopic save(Topic topic, TopicRevision revision, long expectedVersion, boolean newRevision);
	void softDelete(Topic topic, long expectedVersion);
	PublishedTopicVersion publish(PublishedTopicVersion version);
	java.util.Optional<PublishedTopicVersion> findCurrent(Long siteId, Long topicId);
	java.util.Optional<PublishedTopicVersion> findPublic(Long siteId, String slug);
	PublicTopicPage listPublic(Long siteId, int page, int size);
	TopicReviewRecord append(TopicReviewRecord record);
	List<TopicReviewRecord> records(Long siteId, Long topicId);
	TopicPage list(Long siteId, String query, TopicPublicationState publicationState, TopicReviewState reviewState, int page, int size);
	TopicPage reviewQueue(Long siteId, int page, int size);
	List<DueTopic> findDueIds(java.time.Instant now, int limit);
	java.util.Optional<LoadedTopic> findScheduledForUpdate(Long siteId, Long topicId, java.time.Instant now);
	record DueTopic(Long topicId, Long siteId) {}
	record TopicPage(List<LoadedTopic> items, long total) {}
	record PublicTopicPage(List<PublishedTopicVersion> items, long total) {}
}
