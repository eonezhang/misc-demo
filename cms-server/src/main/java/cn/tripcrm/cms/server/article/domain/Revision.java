package cn.tripcrm.cms.server.article.domain;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.article.domain.value.ReviewReason;
import cn.tripcrm.cms.server.article.domain.value.ReviewState;
import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.Objects;

/**
 * A revision is an immutable content snapshot; only the active revision is editable.
 * Canonical constructor is used for persistence hydration; use {@link #create} or
 * {@link #startFromPublished} for domain creation.
 */
public record Revision(Long id, Long siteId, Long articleId, ArticleContent content, ReviewState reviewState,
		Instant submittedAt, Long submittedBy, String submissionNote, Instant publishAt, long version,
		Instant createdAt, Instant updatedAt, long updatedBy, boolean active) {

	public Revision {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(content, "content");
		Objects.requireNonNull(reviewState, "reviewState");
		Objects.requireNonNull(createdAt, "createdAt");
		Objects.requireNonNull(updatedAt, "updatedAt");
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
	public Revision revise(ArticleContent newContent, long expectedVersion, long editorId, Instant editedAt) {
		requireVersion(expectedVersion);
		if (!active || !reviewState.editable()) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_NOT_EDITABLE, reviewState.name());
		}
		ReviewState next = reviewState == ReviewState.REJECTED ? ReviewState.DRAFT : reviewState;
		return copy(newContent, next, null, null, null, version + 1, editorId, editedAt, true);
	}

	public Revision reopenAfterWithdrawal(long expectedVersion, long actorId, Instant reopenedAt) {
		requireVersion(expectedVersion);
		return copy(content, ReviewState.DRAFT, null, null, null, version + 1, actorId, reopenedAt, true);
	}

	public Revision submit(String note, long expectedVersion, long submitterId, Instant submittedAt) {
		requireVersion(expectedVersion);
		if (!active || !reviewState.editable()) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_REVIEW_STATE_CONFLICT,
					"submit", reviewState.name());
		}
		return copy(content, ReviewState.IN_REVIEW, submittedAt, submitterId, validatedNote(note), version + 1,
				submitterId, submittedAt, true);
	}

	public Revision withdrawSubmission(long expectedVersion, long actorId, Instant withdrawnAt) {
		requireVersion(expectedVersion);
		if (!reviewState.underReview()) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_REVIEW_STATE_CONFLICT,
					"withdraw submission", reviewState.name());
		}
		return copy(content, ReviewState.DRAFT, null, null, null, version + 1, actorId, withdrawnAt, true);
	}

	public Revision approve(Instant publishAt, long expectedVersion, long reviewerId, Instant reviewedAt) {
		boolean staysActiveUntilDue = publishAt != null;
		return decide(ReviewState.APPROVED, publishAt, expectedVersion, reviewerId, reviewedAt, staysActiveUntilDue);
	}

	public Revision reject(ReviewReason reason, long expectedVersion, long reviewerId, Instant reviewedAt) {
		Objects.requireNonNull(reason, "reason");
		return decide(ReviewState.REJECTED, null, expectedVersion, reviewerId, reviewedAt, true);
	}

	private Revision decide(ReviewState next, Instant scheduledAt, long expectedVersion, long actorId, Instant at,
			boolean nextActive) {
		requireVersion(expectedVersion);
		if (!active || !reviewState.underReview()) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_REVIEW_STATE_CONFLICT,
					"review", reviewState.name());
		}
		return copy(content, next, submittedAt, submittedBy, submissionNote, version + 1, actorId, at, nextActive,
				scheduledAt);
	}

	public Revision markPublished(long expectedVersion, long actorId, Instant at) {
		requireVersion(expectedVersion);
		if (reviewState != ReviewState.APPROVED || publishAt == null) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_SCHEDULE_CONFLICT,
					reviewState.name(), publishAt != null);
		}
		return copy(content, ReviewState.APPROVED, submittedAt, submittedBy, submissionNote, version + 1,
			actorId, at, false, null);
	}

	public void requirePendingApprovedSchedule() {
		if (reviewState != ReviewState.APPROVED || publishAt == null) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_SCHEDULE_CONFLICT,
					reviewState.name(), publishAt != null);
		}
	}

	public Revision voidSchedule(long expectedVersion, long actorId, Instant at) {
		requireVersion(expectedVersion);
		if (publishAt == null) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_SCHEDULE_CONFLICT,
					reviewState.name(), false);
		}
		return copy(content, ReviewState.DRAFT, null, null, null, version + 1, actorId, at, true, null);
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
			throw new BusinessException(ArticleErrorCode.ARTICLE_VERSION_CONFLICT,
					articleId, version, updatedBy);
		}
	}

	private static String validatedNote(String note) {
		return note == null || note.isBlank() ? null : note.strip();
	}
}
