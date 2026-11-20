package cn.tripcrm.cms.server.article.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 文章聚合根（GLOSSARY: Article）：身份、永久链接、栏目归属、作者与两份状态中的线上事实。
 * 内容本身在唯一的一份 {@link Revision} 里；已上线时前台读的是被冻结的 {@link PublishedVersion}。
 * 不可变，且不含任何框架类型。
 */
public final class Article {

	private static final int MIN_SLUG_LENGTH = 4;
	private static final int MAX_SLUG_LENGTH = 80;
	private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");

	private final Long id;
	private final Long siteId;
	private final String slug;
	private final Long columnId;
	private final PublicationState publicationState;
	private final Instant publishedAt;
	private final long viewCount;
	private final long authorId;
	private final long version;
	private final long createdBy;
	private final long updatedBy;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final Instant deletedAt;

	private Article(Long id, Long siteId, String slug, Long columnId, PublicationState publicationState,
			Instant publishedAt, long viewCount, long authorId, long version, long createdBy, long updatedBy,
			Instant createdAt, Instant updatedAt, Instant deletedAt) {
		this.id = id;
		this.siteId = siteId;
		this.slug = slug;
		this.columnId = columnId;
		this.publicationState = publicationState;
		this.publishedAt = publishedAt;
		this.viewCount = viewCount;
		this.authorId = authorId;
		this.version = version;
		this.createdBy = createdBy;
		this.updatedBy = updatedBy;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.deletedAt = deletedAt;
	}

	/** 新建草稿：线上状态是未上线，版本从 1 开始；slug 可以暂缺（只填标题也能存下）。 */
	public static Article create(Long siteId, String slug, Long columnId, long authorId, Instant createdAt) {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(createdAt, "createdAt");
		return new Article(null, siteId, validatedSlug(slug), columnId, PublicationState.NOT_PUBLISHED,
				null, 0, authorId, 1, authorId, authorId, createdAt, createdAt, null);
	}

	/** 从存储里还原。 */
	public static Article stored(Long id, Long siteId, String slug, Long columnId,
			PublicationState publicationState, Instant publishedAt, long viewCount, long authorId, long version,
			long createdBy, long updatedBy, Instant createdAt, Instant updatedAt, Instant deletedAt) {
		return new Article(Objects.requireNonNull(id, "id"), Objects.requireNonNull(siteId, "siteId"), slug,
				columnId, Objects.requireNonNull(publicationState, "publicationState"), publishedAt, viewCount,
				authorId, version, createdBy, updatedBy, Objects.requireNonNull(createdAt, "createdAt"),
				Objects.requireNonNull(updatedAt, "updatedAt"), deletedAt);
	}

	/**
	 * 编辑结构字段（slug 与栏目）：线上状态不因编辑而改变。
	 * 只有携带的版本仍是当前版本才允许推进，否则抛出版本冲突（无自动合并）。
	 *
	 * <p>刻意的运维风险（docs/operations.md，不要"顺手修掉"）：已发布文章的 slug 一旦修改，
	 * 旧链接立即 404；本期不做 301，也不保留 slug 历史。
	 */
	public Article revise(String newSlug, Long newColumnId, long expectedVersion, long editorId,
			Instant editedAt) {
		requireVersion(expectedVersion);
		return new Article(id, siteId, validatedSlug(newSlug), newColumnId, publicationState, publishedAt,
				viewCount, authorId, version + 1, createdBy, editorId, createdAt,
				Objects.requireNonNull(editedAt, "editedAt"), deletedAt);
	}

	/**
	 * 审核类动作不改变线上事实，也不碰 slug 与栏目，只推进聚合版本。
	 * 文章版本与 Revision 版本始终保持一致，前端因此可以只带一个 expectedVersion。
	 */
	public Article advanceVersion(long expectedVersion, long actorId, Instant changedAt) {
		requireVersion(expectedVersion);
		return new Article(id, siteId, slug, columnId, publicationState, publishedAt, viewCount, authorId,
				version + 1, createdBy, actorId, createdAt, Objects.requireNonNull(changedAt, "changedAt"),
				deletedAt);
	}

	/**
	 * 审核通过即上线（ADR-0002）：线上事实推进为已上线，并记下这次的发布时间。
	 * 再次编辑并重新过审时也走这里——线上内容被新版本替换，状态仍是已上线。
	 */
	public Article publish(long expectedVersion, long actorId, Instant publishedAt) {
		requireVersion(expectedVersion);
		return new Article(id, siteId, slug, columnId, PublicationState.PUBLISHED,
				Objects.requireNonNull(publishedAt, "publishedAt"), viewCount, authorId, version + 1, createdBy,
				actorId, createdAt, publishedAt, deletedAt);
	}

	/** 撤回只作用于已上线的文章：线上内容立即消失，但内容本身保留下来等待重新过审。 */
	public Article withdraw(long expectedVersion, long actorId, Instant withdrawnAt) {
		requireVersion(expectedVersion);
		if (publicationState != PublicationState.PUBLISHED) {
			throw new ArticleDomainException.PublicationTransitionNotAllowed("withdraw", publicationState);
		}
		return new Article(id, siteId, slug, columnId, PublicationState.WITHDRAWN, publishedAt, viewCount,
				authorId, version + 1, createdBy, actorId, createdAt,
				Objects.requireNonNull(withdrawnAt, "withdrawnAt"), deletedAt);
	}

	/**
	 * 已上线或已通过的内容不能直接删：删除会让线上内容凭空消失，必须先撤回。
	 * 已撤回（或从未上线）的草稿可以软删，软删是终态。
	 */
	public void requireSoftDeletable(Revision revision) {
		if (publicationState == PublicationState.PUBLISHED || revision.reviewState() == ReviewState.APPROVED) {
			throw new ArticleDomainException.DeletionNotAllowed(id, slug, publicationState, revision.reviewState());
		}
	}

	/** 软删终态：from 前台与所有默认列表消失，slug 立即释放可复用。 */
	public Article softDelete(long expectedVersion, long actorId, Instant deletedAt) {
		requireVersion(expectedVersion);
		return new Article(id, siteId, slug, columnId, publicationState, publishedAt, viewCount, authorId,
				version + 1, createdBy, actorId, createdAt, Objects.requireNonNull(deletedAt, "deletedAt"),
				deletedAt);
	}

	/**
	 * 线上内容处于冻结状态：文章已上线（PUBLISHED），且当前 Revision 已通过审核（APPROVED）。
	 *
	 * <p>注意：预约发布执行时 {@code Revision.markPublished()} 会将 {@code active} 置为 {@code false}，
	 * 此后 {@link cn.tripcrm.cms.server.article.infrastructure.persistence.ArticleRepositoryAdapter#currentRevision}
	 * 的 fallback 会返回这唯一一份 Revision（active=false，但这是预约发布路径的正常状态）。
	 * 因此此处 <strong>不</strong>检查 {@code active}：预约上线后文章也处于冻结状态，应允许开启编辑。
	 *
	 * <p>S1（从历史 Revision 重建内容）的防线在 {@link #beginEditingWhileLive}：它直接从
	 * {@link Revision#startFromPublished} 创建全新的 Revision，而非修改既有的；
	 * 因此即使 fallback 偶尔返回了错误的历史 Revision，新的 Revision 也不会继承其版本号之外的任何状态。
	 */
	public boolean liveFrozen(Revision revision) {
		return publicationState == PublicationState.PUBLISHED
				&& revision.reviewState() == ReviewState.APPROVED;
	}

	/**
	 * 文章首次发布后 slug 不可变：修改 slug 会让外链失效，前台缓存键也随之失效。
	 * 草稿阶段可以任意改写；上线后只有沿用现有 slug 才合法。
	 *
	 * <p>传入 {@code null} 表示"保留现有 slug"，视为合法。
	 */
	public void requireSlugMutable(String newSlug) {
		if (publicationState == PublicationState.PUBLISHED
				&& newSlug != null
				&& !newSlug.equals(slug)) {
			throw new ArticleDomainException.SlugImmutable(slug, newSlug);
		}
	}

	/**
	 * 内容编辑入口：草稿与被打回的内容直接改写；已上线文章的已通过内容解锁回草稿再改写——
	 * 线上那份是冻结副本，因此编辑不改变线上事实，读者在再次过审前读到的仍是旧内容。
	 */
	public Revision beginEditing(Revision revision, ArticleContent newContent, long expectedVersion,
			long editorId, Instant editedAt) {
		requireVersion(expectedVersion);
		if (liveFrozen(revision)) {
			return revision.reopenForEditing(newContent, expectedVersion, editorId, editedAt);
		}
		return revision.revise(newContent, expectedVersion, editorId, editedAt);
	}

	/**
	 * 在已上线内容冻结时开启新一轮编辑：Article 版本与新 Revision 版本在同一次调用里同步推进，
	 * 消除两处各自计算后版本号脱钩的风险。
	 *
	 * <p>前提条件：{@link #liveFrozen(Revision)} 为 {@code true}；
	 * 调用方应在调用前通过 {@link #requireSlugMutable(String)} 验证 slug 不可变约束。
	 */
	public LiveEdit beginEditingWhileLive(Long newColumnId, ArticleContent newContent,
			long expectedVersion, long editorId, Instant editedAt) {
		requireVersion(expectedVersion);
		Article advanced = new Article(id, siteId, slug, newColumnId, publicationState, publishedAt,
				viewCount, authorId, version + 1, createdBy, editorId, createdAt,
				Objects.requireNonNull(editedAt, "editedAt"), deletedAt);
		Revision draft = Revision.startFromPublished(siteId, id, newContent, editorId, editedAt, advanced.version());
		return new LiveEdit(advanced, draft);
	}

	/** Article 推进与新 Revision 的原子绑定，保证两者版本号始终一致。 */
	public record LiveEdit(Article article, Revision revision) {}

	/**
	 * 自审自批禁令：提交者本人（以及文章作者）永远不能审这份内容。
	 * 放在领域对象上而不是权限校验里，因为权限映射可被编辑，这条不变式不行。
	 */
	public void requireIndependentReviewer(Revision revision, long reviewerId) {
		if (authorId == reviewerId || (revision.submittedBy() != null
				&& revision.submittedBy() == reviewerId)) {
			throw new ArticleDomainException.SelfReviewForbidden();
		}
	}

	public void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new ArticleDomainException.VersionConflict(expectedVersion, version, updatedBy);
		}
	}

	/** 只有作者本人能改自己创建的草稿；readAny 能看，但不构成修改权。 */
	public boolean ownedBy(long staffAccountId) {
		return authorId == staffAccountId;
	}

	public boolean deleted() {
		return deletedAt != null;
	}

	/**
	 * slug 由人工填写：4–80 字符、小写字母数字与连字符、站点内唯一（唯一性由数据库裁定）。
	 * 空值表示草稿尚未填永久链接——建站时"只填标题"因此可以成立。
	 */
	private static String validatedSlug(String slug) {
		if (slug == null || slug.isBlank()) {
			return null;
		}
		String trimmed = slug.strip();
		if (trimmed.length() < MIN_SLUG_LENGTH || trimmed.length() > MAX_SLUG_LENGTH
				|| !SLUG_PATTERN.matcher(trimmed).matches()) {
			throw new ArticleDomainException.InvalidData("slug", "SLUG_INVALID_FORMAT");
		}
		return trimmed;
	}

	public Long id() {
		return id;
	}

	public Long siteId() {
		return siteId;
	}

	public String slug() {
		return slug;
	}

	public Long columnId() {
		return columnId;
	}

	public PublicationState publicationState() {
		return publicationState;
	}

	public Instant publishedAt() {
		return publishedAt;
	}

	public long viewCount() {
		return viewCount;
	}

	public long authorId() {
		return authorId;
	}

	public long version() {
		return version;
	}

	public long createdBy() {
		return createdBy;
	}

	public long updatedBy() {
		return updatedBy;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}

	public Instant deletedAt() {
		return deletedAt;
	}
}
