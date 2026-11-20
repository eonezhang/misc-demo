package cn.tripcrm.cms.server.article.domain;

import java.time.Instant;

public abstract sealed class ArticleDomainException extends RuntimeException
		permits ArticleDomainException.NotFound,
				ArticleDomainException.VersionConflict,
				ArticleDomainException.InvalidData,
				ArticleDomainException.SlugConflict,
				ArticleDomainException.SlugImmutable,
				ArticleDomainException.NotEditable,
				ArticleDomainException.DeletionNotAllowed,
				ArticleDomainException.PublicationTransitionNotAllowed,
				ArticleDomainException.ReviewTransitionNotAllowed,
				ArticleDomainException.SelfReviewForbidden,
				ArticleDomainException.ScheduledPublicationNotPending,
				ArticleDomainException.ScheduledPublicationOutOfWindow {

	protected ArticleDomainException(String message) {
		super(message);
	}

	/** 本站点下没有这篇文章：与站点不存在一样按 404 处理，不泄露别的站点是否有这篇。 */
	public static final class NotFound extends ArticleDomainException {
		private final Long articleId;
		private final String slug;

		public NotFound(Long articleId) {
			super("article " + articleId + " does not exist in this site");
			this.articleId = articleId;
			this.slug = null;
		}

		/** 前台按 slug 读取未上线、已撤回或已软删的文章：对外与"不存在"是同一件事。 */
		public NotFound(String slug) {
			super("article " + slug + " is not publicly available in this site");
			this.articleId = null;
			this.slug = slug;
		}

		public Long articleId() {
			return articleId;
		}

		public String slug() {
			return slug;
		}
	}

	/**
	 * 乐观锁冲突：别人已经改过这篇文章。领域只知道账号 id，用户名由应用层补上，
	 * 因此 409 的响应能直接告诉调用方"对方是谁、版本走到哪了"。
	 */
	public static final class VersionConflict extends ArticleDomainException {
		private final long expectedVersion;
		private final long currentVersion;
		private final Long lastModifiedBy;

		public VersionConflict(long expectedVersion, long currentVersion, Long lastModifiedBy) {
			super("expected version " + expectedVersion + " but the article is at " + currentVersion);
			this.expectedVersion = expectedVersion;
			this.currentVersion = currentVersion;
			this.lastModifiedBy = lastModifiedBy;
		}

		public long expectedVersion() {
			return expectedVersion;
		}

		public long currentVersion() {
			return currentVersion;
		}

		public Long lastModifiedBy() {
			return lastModifiedBy;
		}
	}

	/** 字段级文章校验问题：errors 的键是字段名，值是机器可读的规则码。 */
	public static final class InvalidData extends ArticleDomainException {
		private final String field;
		private final String reason;

		public InvalidData(String field, String reason) {
			super(field + ": " + reason);
			this.field = field;
			this.reason = reason;
		}

		public String field() {
			return field;
		}

		public String reason() {
			return reason;
		}
	}

	/** slug 站点内唯一（只覆盖未删除的文章）；撞车由数据库唯一索引裁定，翻译成 409。 */
	public static final class SlugConflict extends ArticleDomainException {
		private final String slug;

		public SlugConflict(String slug) {
			super("slug already exists in this site: " + slug);
			this.slug = slug;
		}

		public String slug() {
			return slug;
		}
	}

	/**
	 * 已上线文章的 slug 首次发布后不可变：改 slug 会让外链失效、污染前台缓存键。
	 * 这是线上内容冻结规则的一部分，不是字段格式校验，因此独立成类型而不是借用 {@link InvalidData} 的字符串码。
	 */
	public static final class SlugImmutable extends ArticleDomainException {
		private final String currentSlug;
		private final String requestedSlug;

		public SlugImmutable(String currentSlug, String requestedSlug) {
			super("slug of a published article is immutable: " + currentSlug);
			this.currentSlug = currentSlug;
			this.requestedSlug = requestedSlug;
		}

		public String currentSlug() {
			return currentSlug;
		}

		public String requestedSlug() {
			return requestedSlug;
		}
	}

	/**
	 * 这份内容此刻不可编辑：待审的内容锁定，已通过的内容已冻结。
	 * 作者要改，只能等审核人打回（或撤回提交）。
	 */
	public static final class NotEditable extends ArticleDomainException {
		private final ReviewState reviewState;

		public NotEditable(ReviewState reviewState) {
			super("a revision in " + reviewState + " cannot be edited");
			this.reviewState = reviewState;
		}

		public ReviewState reviewState() {
			return reviewState;
		}
	}

	/**
	 * 已上线或已通过的内容禁止直接删除：删除会让线上内容凭空消失，必须先撤回。
	 * 未上线且未通过的草稿与已撤回内容可以软删，软删是终态。
	 */
	public static final class DeletionNotAllowed extends ArticleDomainException {
		private final Long articleId;
		private final String slug;
		private final PublicationState publicationState;
		private final ReviewState reviewState;

		public DeletionNotAllowed(Long articleId, String slug, PublicationState publicationState,
				ReviewState reviewState) {
			super("article " + slug + " must be withdrawn before deletion");
			this.articleId = articleId;
			this.slug = slug;
			this.publicationState = publicationState;
			this.reviewState = reviewState;
		}

		public Long articleId() {
			return articleId;
		}

		public String slug() {
			return slug;
		}

		public PublicationState publicationState() {
			return publicationState;
		}

		public ReviewState reviewState() {
			return reviewState;
		}
	}

	/**
	 * 文章此刻不允许执行该线上动作：例如撤回一篇并未上线的内容。
	 * 失败原因是线上状态机，不是版本号；两人同时操作的冲突仍由版本号表达。
	 */
	public static final class PublicationTransitionNotAllowed extends ArticleDomainException {
		private final String action;
		private final PublicationState publicationState;

		public PublicationTransitionNotAllowed(String action, PublicationState publicationState) {
			super("cannot " + action + " an article in " + publicationState);
			this.action = action;
			this.publicationState = publicationState;
		}

		public String action() {
			return action;
		}

		public PublicationState publicationState() {
			return publicationState;
		}
	}

	/**
	 * 这份内容此刻不允许执行该审核动作：例如对已在待审的内容再次提审，或审核一份并未送审的内容。
	 * 失败原因是状态机，不是版本号；两人同时审核的冲突仍由版本号表达。
	 */
	public static final class ReviewTransitionNotAllowed extends ArticleDomainException {
		private final String action;
		private final ReviewState reviewState;

		public ReviewTransitionNotAllowed(String action, ReviewState reviewState) {
			super("cannot " + action + " a revision in " + reviewState);
			this.action = action;
			this.reviewState = reviewState;
		}

		public String action() {
			return action;
		}

		public ReviewState reviewState() {
			return reviewState;
		}
	}

	/**
	 * 自审自批禁令：同一账号不能审核自己提交的那份内容。
	 * 这是领域不变式，角色到权限映射怎么改都不影响它（ADR-0002 允许超管扩权，但不允许自审自批）。
	 */
	public static final class SelfReviewForbidden extends ArticleDomainException {
		public SelfReviewForbidden() {
			super("a staff account cannot review content it submitted for review");
		}
	}

	/**
	 * 请求作废或执行的预约并不存在：这份内容没有待执行的预约时间，或它的审核阶段已不再是被通过。
	 * 与版本冲突不同，这是状态机问题，因此单独成类型而不是假装成字段校验失败。
	 */
	public static final class ScheduledPublicationNotPending extends ArticleDomainException {
		private final ReviewState reviewState;
		private final boolean scheduled;

		public ScheduledPublicationNotPending(ReviewState reviewState, boolean scheduled) {
			super("no pending scheduled publication in " + reviewState + " (scheduled=" + scheduled + ")");
			this.reviewState = reviewState;
			this.scheduled = scheduled;
		}

		public ReviewState reviewState() {
			return reviewState;
		}

		public boolean scheduled() {
			return scheduled;
		}
	}

	/**
	 * 预约时间落在合法区间之外：早于当前时间 +2 分钟或晚于 +90 天（ADR-0006）。
	 * 异常携带校验时刻算出的区间边界，响应可以据此说明合法区间而不是只给一句"不合法"。
	 */
	public static final class ScheduledPublicationOutOfWindow extends ArticleDomainException {
		private final Instant earliest;
		private final Instant latest;

		public ScheduledPublicationOutOfWindow(Instant earliest, Instant latest) {
			super("scheduled publication must be between " + earliest + " and " + latest);
			this.earliest = earliest;
			this.latest = latest;
		}

		public Instant earliest() {
			return earliest;
		}

		public Instant latest() {
			return latest;
		}
	}
}
