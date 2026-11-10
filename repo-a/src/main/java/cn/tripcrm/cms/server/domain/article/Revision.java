package cn.tripcrm.cms.server.domain.article;

import java.time.Instant;
import java.util.Objects;

/**
 * 一篇文章正在被编辑的那份内容（GLOSSARY: Revision）。一篇文章同时最多一份，
 * 它是否上线与线上内容互不影响。提审把这份内容交进审核队列并冻结编辑；撤回提交让它回到草稿。
 *
 * <p>被认可时若带了预约时间，这个 UTC 瞬时挂在这份 Revision 上（{@link #publishAt()}）；
 * 到期由轮询推进为已上线，预约被反悔时清空时间而审核阶段仍是已通过。不可变，且不含任何框架类型。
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
	private final Instant publishAt;
	private final long version;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final long updatedBy;

	private Revision(Long id, Long siteId, Long articleId, ArticleContent content, ReviewState reviewState,
			Instant submittedAt, Long submittedBy, String submissionNote, Instant publishAt, long version,
			Instant createdAt, Instant updatedAt, long updatedBy) {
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
	}

	/** articleId 在插入文章之前还不知道；适配器落库后回填。 */
	public static Revision create(Long siteId, ArticleContent content, long authorId, Instant createdAt) {
		return new Revision(null, Objects.requireNonNull(siteId, "siteId"), null,
				Objects.requireNonNull(content, "content"), ReviewState.DRAFT, null, null, null, null, 1,
				Objects.requireNonNull(createdAt, "createdAt"), createdAt, authorId);
	}

	public static Revision stored(Long id, Long siteId, Long articleId, ArticleContent content,
			ReviewState reviewState, Instant submittedAt, Long submittedBy, String submissionNote,
			Instant publishAt, long version, Instant createdAt, Instant updatedAt, long updatedBy) {
		return new Revision(Objects.requireNonNull(id, "id"), siteId, articleId, content, reviewState,
				submittedAt, submittedBy, submissionNote, publishAt, version, createdAt, updatedAt, updatedBy);
	}

	/**
	 * 保存一次编辑：待审与已通过的内容锁定，只有草稿与被打回的内容可写；
	 * 被打回的内容一旦编辑就回到草稿（重新提审前仍是草稿），上一次提交的说明随之作废。
	 */
	public Revision revise(ArticleContent newContent, long expectedVersion, long editorId,
			Instant editedAt) {
		requireVersion(expectedVersion);
		if (!reviewState.editable()) {
			throw new ArticleDomainException.NotEditable(reviewState);
		}
		ReviewState nextState = reviewState == ReviewState.REJECTED ? ReviewState.DRAFT : reviewState;
		return new Revision(id, siteId, articleId, Objects.requireNonNull(newContent, "content"), nextState,
				null, null, null, null, version + 1, createdAt, Objects.requireNonNull(editedAt, "editedAt"),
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
			throw new ArticleDomainException.ReviewTransitionNotAllowed("reopen for editing", reviewState);
		}
		return new Revision(id, siteId, articleId, Objects.requireNonNull(newContent, "content"),
				ReviewState.DRAFT, null, null, null, null, version + 1, createdAt,
				Objects.requireNonNull(editedAt, "editedAt"), editorId);
	}

	/**
	 * 文章被撤回：这份内容回到草稿、上一次提审作废，重新上线必须再次走提审与认可。
	 * 未执行的预约保留到它自己的到期时刻，由轮询统一作废并留痕（ADR-0006）——这样"到期时文章已撤回"
	 * 有确定的观察点，而不是在撤回动作里顺手抹掉。
	 */
	public Revision reopenAfterWithdrawal(long expectedVersion, long actorId, Instant reopenedAt) {
		requireVersion(expectedVersion);
		return new Revision(id, siteId, articleId, content, ReviewState.DRAFT, null, null, null, publishAt,
				version + 1, createdAt, Objects.requireNonNull(reopenedAt, "reopenedAt"), actorId);
	}

	/** 提审：进入待审并冻结编辑，同时记下提交人、提交时刻与一句说明；旧的预约随之作废。 */
	public Revision submit(String note, long expectedVersion, long submitterId, Instant submittedAt) {
		requireVersion(expectedVersion);
		if (!reviewState.editable()) {
			throw new ArticleDomainException.ReviewTransitionNotAllowed("submit", reviewState);
		}
		return new Revision(id, siteId, articleId, content, ReviewState.IN_REVIEW, submittedAt, submitterId,
				validatedNote(note), null, version + 1, createdAt, submittedAt, submitterId);
	}

	/** 撤回提交：只作用于待审内容，回到草稿并可继续编辑；没有留下任何审核结论。 */
	public Revision withdrawSubmission(long expectedVersion, long actorId, Instant withdrawnAt) {
		requireVersion(expectedVersion);
		if (!reviewState.underReview()) {
			throw new ArticleDomainException.ReviewTransitionNotAllowed("withdraw submission", reviewState);
		}
		return new Revision(id, siteId, articleId, content, ReviewState.DRAFT, null, null, null, null,
				version + 1, createdAt, withdrawnAt, actorId);
	}

	/**
	 * 认可：推进审核阶段。publishAt 为空表示立即上线；非空表示把这份内容挂到该 UTC 瞬时上，
	 * 到期由轮询发布（ADR-0002 / ADR-0006）。
	 */
	public Revision approve(Instant publishAt, long expectedVersion, long reviewerId, Instant reviewedAt) {
		return decide(ReviewState.APPROVED, "approve", publishAt, expectedVersion, reviewerId, reviewedAt);
	}

	/** 打回：理由必填，作者改完回到草稿后需要重新提审。 */
	public Revision reject(ReviewReason reason, long expectedVersion, long reviewerId, Instant reviewedAt) {
		return decide(ReviewState.REJECTED, "reject", null, expectedVersion, reviewerId, reviewedAt);
	}

	/**
	 * 预约到点：清空预约时间，审核阶段仍是已通过（内容已在线上），版本继续推进。
	 * 真正的线上事实由文章聚合在同一次迁移里推进。
	 */
	public Revision markPublished(long expectedVersion, long actorId, Instant publishedAt) {
		requireVersion(expectedVersion);
		if (reviewState != ReviewState.APPROVED || publishAt == null) {
			throw new ArticleDomainException.ScheduledPublicationNotPending(reviewState, publishAt != null);
		}
		return new Revision(id, siteId, articleId, content, ReviewState.APPROVED, submittedAt, submittedBy,
				submissionNote, null, version + 1, createdAt,
				Objects.requireNonNull(publishedAt, "publishedAt"), actorId);
	}

	/**
	 * 作废预约：清空时间，状态仍为已通过。到期时文章已撤回、站点已停用，或审核人主动反悔都走这里；
	 * 不报错、不重试，只留下一条审核留痕。
	 */
	public Revision voidSchedule(long expectedVersion, long actorId, Instant voidedAt) {
		requireVersion(expectedVersion);
		if (publishAt == null) {
			throw new ArticleDomainException.ScheduledPublicationNotPending(reviewState, false);
		}
		return new Revision(id, siteId, articleId, content, reviewState, submittedAt, submittedBy,
				submissionNote, null, version + 1, createdAt,
				Objects.requireNonNull(voidedAt, "voidedAt"), actorId);
	}

	private Revision decide(ReviewState nextState, String action, Instant scheduledAt, long expectedVersion,
			long reviewerId, Instant reviewedAt) {
		requireVersion(expectedVersion);
		if (!reviewState.underReview()) {
			throw new ArticleDomainException.ReviewTransitionNotAllowed(action, reviewState);
		}
		return new Revision(id, siteId, articleId, content, nextState, submittedAt, submittedBy,
				submissionNote, scheduledAt, version + 1, createdAt, reviewedAt, reviewerId);
	}

	private void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new ArticleDomainException.VersionConflict(expectedVersion, version, updatedBy);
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

	/** 未到期的预约时间；为空表示没有待执行的预约。 */
	public Instant publishAt() {
		return publishAt;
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
