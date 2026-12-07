package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import java.time.Instant;

public record TopicRevision(Long id, Long siteId, Long topicId, TopicContent content, TopicReviewState reviewState,
		Instant submittedAt, Long submittedBy, String submissionNote, Instant publishAt, long version,
		Instant createdAt, Instant updatedAt, long updatedBy, boolean active) {
	public static TopicRevision create(Long siteId, TopicContent content, long actorId, Instant now) {
		return new TopicRevision(null, siteId, null, content, TopicReviewState.DRAFT, null, null, null, null,
				1, now, now, actorId, true);
	}
	public static TopicRevision fromPublished(Long siteId, Long topicId, TopicContent content, long actorId,
			Instant now, long version) {
		return new TopicRevision(null, siteId, topicId, content, TopicReviewState.DRAFT, null, null, null, null,
				version, now, now, actorId, true);
	}
	public TopicRevision revise(TopicContent next, long expected, long actorId, Instant now) {
		requireVersion(expected);
		if (!active || !reviewState.editable()) throw new BusinessException(TopicErrorCode.TOPIC_NOT_EDITABLE, reviewState);
		return copy(next, TopicReviewState.DRAFT, null, null, null, null, expected + 1, actorId, now, true);
	}
	public TopicRevision submit(String note, long expected, long actorId, Instant now) {
		requireVersion(expected);
		if (!active || !reviewState.editable()) throw new BusinessException(TopicErrorCode.TOPIC_REVIEW_STATE_CONFLICT, "submit", reviewState);
		return copy(content, TopicReviewState.IN_REVIEW, now, actorId, note == null ? null : note.strip(), null, expected + 1, actorId, now, true);
	}
	public TopicRevision withdrawSubmission(long expected, long actorId, Instant now) {
		requireVersion(expected);
		if (reviewState != TopicReviewState.IN_REVIEW) throw new BusinessException(TopicErrorCode.TOPIC_REVIEW_STATE_CONFLICT, "withdrawSubmission", reviewState);
		return copy(content, TopicReviewState.DRAFT, null, null, null, null, expected + 1, actorId, now, true);
	}
	public TopicRevision approve(Instant schedule, long expected, long actorId, Instant now) {
		requireInReview(expected);
		return copy(content, TopicReviewState.APPROVED, submittedAt, submittedBy, submissionNote, schedule, expected + 1, actorId, now, schedule != null);
	}
	public TopicRevision reject(String reason, long expected, long actorId, Instant now) {
		requireInReview(expected);
		if (reason == null || reason.isBlank()) throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "reasonRequired");
		return copy(content, TopicReviewState.REJECTED, submittedAt, submittedBy, submissionNote, null, expected + 1, actorId, now, true);
	}
	public TopicRevision markPublished(long expected, long actorId, Instant now) {
		requireSchedule(expected);
		return copy(content, TopicReviewState.APPROVED, submittedAt, submittedBy, submissionNote, null, expected + 1, actorId, now, false);
	}
	public TopicRevision reopen(long expected, long actorId, Instant now) {
		requireVersion(expected);
		return copy(content, TopicReviewState.DRAFT, null, null, null, null, expected + 1, actorId, now, true);
	}
	public TopicRevision voidSchedule(long expected, long actorId, Instant now) {
		requireSchedule(expected);
		return copy(content, TopicReviewState.DRAFT, null, null, null, null, expected + 1, actorId, now, true);
	}
	private void requireInReview(long expected) { requireVersion(expected); if (reviewState != TopicReviewState.IN_REVIEW || !active) throw new BusinessException(TopicErrorCode.TOPIC_REVIEW_STATE_CONFLICT, "review", reviewState); }
	private void requireSchedule(long expected) { requireVersion(expected); if (reviewState != TopicReviewState.APPROVED || publishAt == null) throw new BusinessException(TopicErrorCode.TOPIC_SCHEDULE_CONFLICT); }
	private void requireVersion(long expected) { if (expected != version) throw new BusinessException(TopicErrorCode.TOPIC_VERSION_CONFLICT, topicId, version, updatedBy); }
	private TopicRevision copy(TopicContent content, TopicReviewState state, Instant submittedAt, Long submittedBy,
			String note, Instant schedule, long version, long actorId, Instant now, boolean active) {
		return new TopicRevision(id, siteId, topicId, content, state, submittedAt, submittedBy, note, schedule,
				version, createdAt, now, actorId, active);
	}
}
