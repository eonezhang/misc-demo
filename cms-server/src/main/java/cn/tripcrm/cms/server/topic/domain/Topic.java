package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

public record Topic(Long id, Long siteId, String slug, TopicPublicationState publicationState,
		Instant publishedAt, long authorId, long version, long createdBy, long updatedBy,
		Instant createdAt, Instant updatedAt, Instant deletedAt) {
	private static final Pattern SLUG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
	public static String validateSlug(String slug) {
		if (slug == null || slug.isBlank()) return null;
		if (!SLUG.matcher(slug).matches() || slug.length() < 4 || slug.length() > 80)
			throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "invalidSlug");
		return slug;
	}
	public static Topic create(Long siteId, long actorId, Instant now) {
		return new Topic(null, siteId, null, TopicPublicationState.NOT_PUBLISHED, null, actorId, 1,
				actorId, actorId, now, now, null);
	}
	public Topic revise(String nextSlug, long expected, long actorId, Instant now) {
		requireVersion(expected);
		if (publicationState != TopicPublicationState.NOT_PUBLISHED && nextSlug != null && !nextSlug.equals(slug))
			throw new BusinessException(TopicErrorCode.TOPIC_SLUG_IMMUTABLE);
		return new Topic(id, siteId, validateSlug(nextSlug == null ? slug : nextSlug), publicationState,
				publishedAt, authorId, version + 1, createdBy, actorId, createdAt, now, deletedAt);
	}
	public Topic advance(long expected, long actorId, Instant now) {
		requireVersion(expected);
		return new Topic(id, siteId, slug, publicationState, publishedAt, authorId, version + 1, createdBy,
				actorId, createdAt, now, deletedAt);
	}
	public Topic publish(long expected, long actorId, Instant now) {
		requireVersion(expected);
		if (slug == null) throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "slugRequired");
		return new Topic(id, siteId, slug, TopicPublicationState.PUBLISHED, now, authorId, version + 1,
				createdBy, actorId, createdAt, now, deletedAt);
	}
	public Topic withdraw(long expected, long actorId, Instant now) {
		requireVersion(expected);
		if (publicationState != TopicPublicationState.PUBLISHED)
			throw new BusinessException(TopicErrorCode.TOPIC_PUBLICATION_STATE_CONFLICT, "withdraw", publicationState);
		return new Topic(id, siteId, slug, TopicPublicationState.WITHDRAWN, publishedAt, authorId, version + 1,
				createdBy, actorId, createdAt, now, deletedAt);
	}
	public void requireDeletable(TopicRevision revision) {
		if (publicationState == TopicPublicationState.PUBLISHED || revision.reviewState() == TopicReviewState.APPROVED)
			throw new BusinessException(TopicErrorCode.TOPIC_DELETE_REQUIRES_WITHDRAWAL);
	}
	public Topic softDelete(long expected, long actorId, Instant now) {
		requireVersion(expected);
		return new Topic(id, siteId, slug, publicationState, publishedAt, authorId, version + 1,
				createdBy, actorId, createdAt, now, now);
	}
	public void requireIndependentReviewer(TopicRevision revision, long reviewerId) {
		if (authorId == reviewerId || Objects.equals(revision.submittedBy(), reviewerId))
			throw new BusinessException(TopicErrorCode.TOPIC_SELF_REVIEW_FORBIDDEN);
	}
	public boolean ownedBy(long actorId) { return authorId == actorId; }
	public boolean liveFrozen(TopicRevision revision) {
		return publicationState == TopicPublicationState.PUBLISHED && revision.reviewState() == TopicReviewState.APPROVED && revision.publishAt() == null;
	}
	public void requireVersion(long expected) {
		if (version != expected) throw new BusinessException(TopicErrorCode.TOPIC_VERSION_CONFLICT, id, version, updatedBy);
	}
}
