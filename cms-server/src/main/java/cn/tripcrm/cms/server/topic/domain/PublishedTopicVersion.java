package cn.tripcrm.cms.server.topic.domain;

import java.time.Instant;

public record PublishedTopicVersion(Long id, Long siteId, Long topicId, Long revisionId,
		TopicContent content, Instant publishedAt) {
	public static PublishedTopicVersion freeze(Long siteId, Long topicId, Long revisionId, TopicContent content, Instant now) {
		return new PublishedTopicVersion(null, siteId, topicId, revisionId, content, now);
	}
}
