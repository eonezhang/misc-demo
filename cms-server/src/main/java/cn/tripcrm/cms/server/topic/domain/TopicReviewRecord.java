package cn.tripcrm.cms.server.topic.domain;

import java.time.Instant;

public record TopicReviewRecord(Long id, Long siteId, Long topicId, Long revisionId, long revisionVersion,
		long actorId, String conclusion, String reason, String publicationType, Instant createdAt) {}
