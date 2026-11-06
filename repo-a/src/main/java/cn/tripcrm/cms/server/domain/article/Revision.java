package cn.tripcrm.cms.server.domain.article;

import java.time.Instant;
import java.util.Objects;

/**
 * 一篇文章正在被编辑的那份内容（GLOSSARY: Revision）。一篇文章同时最多一份，
 * 它是否上线与线上内容互不影响。提审把这份内容交进审核队列并冻结编辑；撤回提交让它回到草稿。
 * 不可变，且不含任何框架类型。
 */
public final class Revision {

	private final Long id;
	private final Long siteId;
	private final Long articleId;
	private final ArticleContent content;
	private final ReviewState reviewState;
	private final Instant submittedAt;
	private final Long submittedBy;
	private final String submissionNote;
	private final long version;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final long updatedBy;

	private Revision(Long id, Long siteId, Long articleId, ArticleContent content, ReviewState reviewState,
			Instant submittedAt, Long submittedBy, String submissionNote, long version, Instant createdAt,
			Instant updatedAt, long updatedBy) {
		this.id = id;
		this.siteId = siteId;
		this.articleId = articleId;
		this.content = content;
		this.reviewState = reviewState;
		this.submittedAt = submittedAt;
		this.submittedBy = submittedBy;
		this.submissionNote = submissionNote;
		this.version = version;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.updatedBy = updatedBy;
	}

	/** articleId 在插入文章之前还不知道；适配器落库后回填。 */
	public static Revision create(Long siteId, ArticleContent content, long authorId, Instant createdAt) {
		return new Revision(null, Objects.requireNonNull(siteId, "siteId"), null,
				Objects.requireNonNull(content, "content"), ReviewState.DRAFT, null, null, null, 1,
				Objects.requireNonNull(createdAt, "createdAt"), createdAt, authorId);
	}

	public static Revision stored(Long id, Long siteId, Long articleId, ArticleContent content,
			ReviewState reviewState, Instant submittedAt, Long submittedBy, String submissionNote, long version,
			Instant createdAt, Instant updatedAt, long updatedBy) {
		return new Revision(Objects.requireNonNull(id, "id"), siteId, articleId, content, reviewState,
				submittedAt, submittedBy, submissionNote, version, createdAt, updatedAt, updatedBy);
	}

	/**
	 * 保存一次编辑：待审与已通过的内容锁定，只有草稿与被打回的内容可写；
	 * 被打回的内容一旦编辑就回到草稿（重新提审前仍是草稿），上一次提交的说明随之作废。
	 */
	public Revision revise(ArticleContent newContent, long expectedVersion, long editorId,
			Instant editedAt) {
		requireVersion(expectedVersion);
		if (!reviewState.editable()) {
			throw new ArticleNotEditableException(reviewState);
		}
		ReviewState nextState = reviewState == ReviewState.REJECTED ? ReviewState.DRAFT : reviewState;
		return new Revision(id, siteId, articleId, Objects.requireNonNull(newContent, "content"), nextState,
				null, null, null, version + 1, createdAt, Objects.requireNonNull(editedAt, "editedAt"),
				editorId);
	}

	/**
	 * 已上线文章再次编辑：被认可的内容解锁回草稿并接受新内容。线上那份已冻结成
	 * {@link PublishedVersion}，所以这次解锁不改变读者看到的内容，直到它再次过审。
	 */
	public Revision reopenForEditing(ArticleContent newContent, long expectedVersion, long editorId,
			Instant editedAt) {
		requireVersion(expectedVersion);
		if (reviewState != ReviewState.APPROVED) {
			throw new ReviewTransitionNotAllowedException("reopen for editing", reviewState);
		}
		return new Revision(id, siteId, articleId, Objects.requireNonNull(newContent, "content"),
				ReviewState.DRAFT, null, null, null, version + 1, createdAt,
				Objects.requireNonNull(editedAt, "editedAt"), editorId);
	}

	/**
	 * 文章被撤回：这份内容回到草稿、上一次提审作废，重新上线必须再次走提审与认可。
	 * "曾经通过"不构成永久通行证（spec §迁移与不变式）。
	 */
	public Revision reopenAfterWithdrawal(long expectedVersion, long actorId, Instant reopenedAt) {
		requireVersion(expectedVersion);
		return new Revision(id, siteId, articleId, content, ReviewState.DRAFT, null, null, null,
				version + 1, createdAt, Objects.requireNonNull(reopenedAt, "reopenedAt"), actorId);
	}

	/** 提审：进入待审并冻结编辑，同时记下提交人、提交时刻与一句说明。 */
	public Revision submit(String note, long expectedVersion, long submitterId, Instant submittedAt) {
		requireVersion(expectedVersion);
		if (!reviewState.editable()) {
			throw new ReviewTransitionNotAllowedException("submit", reviewState);
		}
		return new Revision(id, siteId, articleId, content, ReviewState.IN_REVIEW, submittedAt, submitterId,
				validatedNote(note), version + 1, createdAt, submittedAt, submitterId);
	}

	/** 撤回提交：只作用于待审内容，回到草稿并可继续编辑；没有留下任何审核结论。 */
	public Revision withdrawSubmission(long expectedVersion, long actorId, Instant withdrawnAt) {
		requireVersion(expectedVersion);
		if (!reviewState.underReview()) {
			throw new ReviewTransitionNotAllowedException("withdraw submission", reviewState);
		}
		return new Revision(id, siteId, articleId, content, ReviewState.DRAFT, null, null, null,
				version + 1, createdAt, withdrawnAt, actorId);
	}

	/** 认可：只推进审核阶段；上线由工单 10 的发布路径接上（ADR-0002）。 */
	public Revision approve(long expectedVersion, long reviewerId, Instant reviewedAt) {
		return decide(ReviewState.APPROVED, "approve", expectedVersion, reviewerId, reviewedAt);
	}

	/** 打回：理由必填，作者改完回到草稿后需要重新提审。 */
	public Revision reject(ReviewReason reason, long expectedVersion, long reviewerId, Instant reviewedAt) {
		return decide(ReviewState.REJECTED, "reject", expectedVersion, reviewerId, reviewedAt);
	}

	private Revision decide(ReviewState nextState, String action, long expectedVersion, long reviewerId,
			Instant reviewedAt) {
		requireVersion(expectedVersion);
		if (!reviewState.underReview()) {
			throw new ReviewTransitionNotAllowedException(action, reviewState);
		}
		return new Revision(id, siteId, articleId, content, nextState, submittedAt, submittedBy,
				submissionNote, version + 1, createdAt, reviewedAt, reviewerId);
	}

	private void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new ArticleVersionConflictException(expectedVersion, version, updatedBy);
		}
	}

	private static String validatedNote(String note) {
		if (note == null || note.isBlank()) {
			return null;
		}
		return note.strip();
	}

	public Long id() {
		return id;
	}

	public Long siteId() {
		return siteId;
	}

	public Long articleId() {
		return articleId;
	}

	public ArticleContent content() {
		return content;
	}

	public ReviewState reviewState() {
		return reviewState;
	}

	public Instant submittedAt() {
		return submittedAt;
	}

	public Long submittedBy() {
		return submittedBy;
	}

	public String submissionNote() {
		return submissionNote;
	}

	public long version() {
		return version;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}

	public long updatedBy() {
		return updatedBy;
	}
}
