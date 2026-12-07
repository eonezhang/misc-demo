package cn.tripcrm.cms.server.topic.domain;

import java.time.Instant;

public record LoadedTopic(Topic topic, TopicRevision revision) {
	public static LoadedTopic create(Long siteId, TopicContent content, long actorId, Instant now) {
		return new LoadedTopic(Topic.create(siteId, actorId, now), TopicRevision.create(siteId, content, actorId, now));
	}
	public EditOutcome edit(String slug, TopicContent content, long expected, long actorId, Instant now) {
		String effectiveSlug = slug == null ? topic.slug() : slug;
		TopicContent next = content.withSlug(effectiveSlug);
		if (topic.liveFrozen(revision)) {
			Topic advanced = topic.revise(effectiveSlug, expected, actorId, now);
			return new EditOutcome(new LoadedTopic(advanced, TopicRevision.fromPublished(topic.siteId(), topic.id(), next, actorId, now, advanced.version())), true);
		}
		return new EditOutcome(new LoadedTopic(topic.revise(effectiveSlug, expected, actorId, now), revision.revise(next, expected, actorId, now)), false);
	}
	public LoadedTopic submit(String note, long expected, long actorId, Instant now) {
		return new LoadedTopic(topic.advance(expected, actorId, now), revision.submit(note, expected, actorId, now));
	}
	public LoadedTopic withdrawSubmission(long expected, long actorId, Instant now) {
		return new LoadedTopic(topic.advance(expected, actorId, now), revision.withdrawSubmission(expected, actorId, now));
	}
	public ReviewOutcome review(boolean approved, String reason, Instant publishAt, long expected, long actorId, Instant now) {
		topic.requireIndependentReviewer(revision, actorId);
		if (publishAt != null) TopicScheduledPublication.withinWindow(publishAt, now);
		if (approved) {
			Topic nextTopic = publishAt == null ? topic.publish(expected, actorId, now) : topic.advance(expected, actorId, now);
			TopicRevision nextRevision = revision.approve(publishAt, expected, actorId, now);
			return new ReviewOutcome(new LoadedTopic(nextTopic, nextRevision), publishAt == null ? PublishedTopicVersion.freeze(topic.siteId(), topic.id(), revision.id(), revision.content(), now) : null,
					record(actorId, "APPROVE", reason, publishAt == null ? "IMMEDIATE" : "SCHEDULED", now));
		}
		return new ReviewOutcome(new LoadedTopic(topic.advance(expected, actorId, now), revision.reject(reason, expected, actorId, now)), null, record(actorId, "REJECT", reason, null, now));
	}
	public ReviewOutcome publishDue(Instant now) {
		long expected = topic.version(); long actorId = revision.updatedBy();
		return new ReviewOutcome(new LoadedTopic(topic.publish(expected, actorId, now), revision.markPublished(expected, actorId, now)),
				PublishedTopicVersion.freeze(topic.siteId(), topic.id(), revision.id(), revision.content(), now), record(actorId, "PUBLISH", null, "SCHEDULED", now));
	}
	public TransitionOutcome withdraw(String reason, long expected, long actorId, Instant now) {
		if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Withdrawal reason required");
		return new TransitionOutcome(new LoadedTopic(topic.withdraw(expected, actorId, now), revision.reopen(expected, actorId, now)), record(actorId, "WITHDRAW", reason, null, now));
	}
	public TransitionOutcome cancelSchedule(long expected, long actorId, Instant now) {
		return new TransitionOutcome(new LoadedTopic(topic.advance(expected, actorId, now), revision.voidSchedule(expected, actorId, now)), record(actorId, "SCHEDULE_VOIDED", null, null, now));
	}
	public TransitionOutcome voidDueSchedule(Instant now, String reason) {
		long expected = topic.version();
		long actorId = revision.updatedBy();
		return new TransitionOutcome(new LoadedTopic(topic.advance(expected, actorId, now),
				revision.voidSchedule(expected, actorId, now)), record(actorId, "SCHEDULE_VOIDED", reason, null, now));
	}
	public Topic softDelete(long actorId, Instant now) { topic.requireDeletable(revision); return topic.softDelete(topic.version(), actorId, now); }
	public boolean ownedBy(long actorId) { return topic.ownedBy(actorId); }
	private TopicReviewRecord record(long actorId, String conclusion, String reason, String publicationType, Instant now) {
		return new TopicReviewRecord(null, topic.siteId(), topic.id(), revision.id(), revision.version(), actorId, conclusion, reason, publicationType, now);
	}
	public record EditOutcome(LoadedTopic updated, boolean newRevision) {}
	public record ReviewOutcome(LoadedTopic updated, PublishedTopicVersion published, TopicReviewRecord record) {}
	public record TransitionOutcome(LoadedTopic updated, TopicReviewRecord record) {}
}
