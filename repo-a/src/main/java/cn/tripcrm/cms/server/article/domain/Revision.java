package cn.tripcrm.cms.server.article.domain;

import java.time.Instant;
import java.util.Objects;

/** A revision is an immutable content snapshot; only the active revision is editable. */
public final class Revision {

	private final Long id;
	private final Long siteId;
	private final Long articleId;
	private final ArticleContent content;
	private final ReviewState reviewState;
	private final Instant submittedAt;
	private final Long submittedBy;
	private final String submissionNote;
	private final Instant publishAt;
	private final long version;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final long updatedBy;
	private final boolean active;

	private Revision(Long id, Long siteId, Long articleId, ArticleContent content, ReviewState reviewState,
			Instant submittedAt, Long submittedBy, String submissionNote, Instant publishAt, long version,
			Instant createdAt, Instant updatedAt, long updatedBy, boolean active) {
		this.id = id;
		this.siteId = siteId;
		this.articleId = articleId;
		this.content = content;
		this.reviewState = reviewState;
		this.submittedAt = submittedAt;
		this.submittedBy = submittedBy;
		this.submissionNote = submissionNote;
		this.publishAt = publishAt;
		this.version = version;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.updatedBy = updatedBy;
		this.active = active;
	}

	public static Revision create(Long siteId, ArticleContent content, long authorId, Instant createdAt) {
		return new Revision(null, Objects.requireNonNull(siteId, "siteId"), null, content, ReviewState.DRAFT,
				null, null, null, null, 1, Objects.requireNonNull(createdAt), createdAt, authorId, true);
	}

	/**
	 * 已发布文章开始下一版：新 Revision 与推进后的 Article 携带同一版本号，内容就是本次编辑结果。
	 * 版本号由调用方从 Article 派生，两份版本号因此不可能脱钩。
	 */
	public static Revision startFromPublished(Long siteId, Long articleId, ArticleContent content, long editorId,
			Instant createdAt, long version) {
		return new Revision(null, siteId, articleId, content, ReviewState.DRAFT, null, null, null, null, version,
				Objects.requireNonNull(createdAt), createdAt, editorId, true);
	}
	public static Revision stored(Long id, Long siteId, Long articleId, ArticleContent content,
			ReviewState reviewState, Instant submittedAt, Long submittedBy, String submissionNote,
			Instant publishAt, long version, Instant createdAt, Instant updatedAt, long updatedBy) {
		return stored(id, siteId, articleId, content, reviewState, submittedAt, submittedBy, submissionNote,
				publishAt, version, createdAt, updatedAt, updatedBy, true);
	}
	public static Revision stored(Long id, Long siteId, Long articleId, ArticleContent content,
			ReviewState reviewState, Instant submittedAt, Long submittedBy, String submissionNote,
			Instant publishAt, long version, Instant createdAt, Instant updatedAt, long updatedBy, boolean active) {
		return new Revision(Objects.requireNonNull(id), siteId, articleId, content, reviewState, submittedAt,
				submittedBy, submissionNote, publishAt, version, createdAt, updatedAt, updatedBy, active);
	}
	public Revision revise(ArticleContent newContent, long expectedVersion, long editorId, Instant editedAt) {
		requireVersion(expectedVersion);
		if (!active || !reviewState.editable()) {
			throw new ArticleDomainException.NotEditable(reviewState);
		}
		ReviewState next = reviewState == ReviewState.REJECTED ? ReviewState.DRAFT : reviewState;
		return copy(newContent, next, null, null, null, version + 1, editorId, editedAt, true);
	}

	public Revision reopenForEditing(ArticleContent newContent, long expectedVersion, long editorId, Instant editedAt) {
		requireVersion(expectedVersion);
		if (!active || reviewState != ReviewState.APPROVED) {
			throw new ArticleDomainException.ReviewTransitionNotAllowed("reopen for editing", reviewState);
		}
		return copy(newContent, ReviewState.DRAFT, null, null, null, version + 1, editorId, editedAt, true);
	}

	public Revision reopenAfterWithdrawal(long expectedVersion, long actorId, Instant reopenedAt) {
		requireVersion(expectedVersion);
		return copy(content, ReviewState.DRAFT, null, null, null, version + 1, actorId, reopenedAt, true);
	}

	public Revision submit(String note, long expectedVersion, long submitterId, Instant submittedAt) {
		requireVersion(expectedVersion);
		if (!active || !reviewState.editable()) {
			throw new ArticleDomainException.ReviewTransitionNotAllowed("submit", reviewState);
		}
		return copy(content, ReviewState.IN_REVIEW, submittedAt, submitterId, validatedNote(note), version + 1,
				submitterId, submittedAt, true);
	}

	public Revision withdrawSubmission(long expectedVersion, long actorId, Instant withdrawnAt) {
		requireVersion(expectedVersion);
		if (!reviewState.underReview()) {
			throw new ArticleDomainException.ReviewTransitionNotAllowed("withdraw submission", reviewState);
		}
		return copy(content, ReviewState.DRAFT, null, null, null, version + 1, actorId, withdrawnAt, true);
	}

	public Revision approve(Instant publishAt, long expectedVersion, long reviewerId, Instant reviewedAt) {
		return decide(ReviewState.APPROVED, publishAt, expectedVersion, reviewerId, reviewedAt);
	}

	public Revision reject(ReviewReason reason, long expectedVersion, long reviewerId, Instant reviewedAt) {
		return decide(ReviewState.REJECTED, null, expectedVersion, reviewerId, reviewedAt);
	}

	private Revision decide(ReviewState next, Instant scheduledAt, long expectedVersion, long actorId, Instant at) {
		requireVersion(expectedVersion);
		if (!active || !reviewState.underReview()) {
			throw new ArticleDomainException.ReviewTransitionNotAllowed("review", reviewState);
		}
		return copy(content, next, submittedAt, submittedBy, submissionNote, version + 1, actorId, at, true,
				scheduledAt);
	}

	public Revision markPublished(long expectedVersion, long actorId, Instant at) {
		requireVersion(expectedVersion);
		if (reviewState != ReviewState.APPROVED || publishAt == null) {
			throw new ArticleDomainException.ScheduledPublicationNotPending(reviewState, publishAt != null);
		}
		return copy(content, ReviewState.APPROVED, submittedAt, submittedBy, submissionNote, version + 1,
			actorId, at, false, null);
	}

	public Revision voidSchedule(long expectedVersion, long actorId, Instant at) {
		requireVersion(expectedVersion);
		if (publishAt == null) {
			throw new ArticleDomainException.ScheduledPublicationNotPending(reviewState, false);
		}
		return copy(content, ReviewState.DRAFT, null, null, null, version + 1, actorId, at, true, null);
	}

	public Revision completed() {
		return copy(content, ReviewState.APPROVED, submittedAt, submittedBy, submissionNote, version, updatedBy,
			updatedAt, false, null);
	}

	private Revision copy(ArticleContent content, ReviewState state, Instant submittedAt, Long submittedBy,
			String note, long version, long actorId, Instant at, boolean active) {
		return copy(content, state, submittedAt, submittedBy, note, version, actorId, at, active, publishAt);
	}

	private Revision copy(ArticleContent content, ReviewState state, Instant submittedAt, Long submittedBy,
			String note, long version, long actorId, Instant at, boolean active, Instant scheduledAt) {
		return new Revision(id, siteId, articleId, content, state, submittedAt, submittedBy, note, scheduledAt,
				version, createdAt, Objects.requireNonNull(at), actorId, active);
	}

	private void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new ArticleDomainException.VersionConflict(expectedVersion, version, updatedBy);
		}
	}

	private static String validatedNote(String note) {
		return note == null || note.isBlank() ? null : note.strip();
	}

	public Long id() { return id; }
	public Long siteId() { return siteId; }
	public Long articleId() { return articleId; }
	public ArticleContent content() { return content; }
	public ReviewState reviewState() { return reviewState; }
	public Instant submittedAt() { return submittedAt; }
	public Long submittedBy() { return submittedBy; }
	public String submissionNote() { return submissionNote; }
	public Instant publishAt() { return publishAt; }
	public long version() { return version; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long updatedBy() { return updatedBy; }
	public boolean active() { return active; }
}
