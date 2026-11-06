package cn.tripcrm.cms.server.domain.article;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 文章聚合根（GLOSSARY: Article）：身份、永久链接、栏目归属、作者与两份状态中的线上事实。
 * 内容本身在唯一的一份 {@link Revision} 里；本工单只负责创建草稿与编辑草稿。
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
	private final long authorId;
	private final long version;
	private final long createdBy;
	private final long updatedBy;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final Instant deletedAt;

	private Article(Long id, Long siteId, String slug, Long columnId, PublicationState publicationState,
			long authorId, long version, long createdBy, long updatedBy, Instant createdAt, Instant updatedAt,
			Instant deletedAt) {
		this.id = id;
		this.siteId = siteId;
		this.slug = slug;
		this.columnId = columnId;
		this.publicationState = publicationState;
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
				authorId, 1, authorId, authorId, createdAt, createdAt, null);
	}

	/** 从存储里还原。 */
	public static Article stored(Long id, Long siteId, String slug, Long columnId,
			PublicationState publicationState, long authorId, long version, long createdBy, long updatedBy,
			Instant createdAt, Instant updatedAt, Instant deletedAt) {
		return new Article(Objects.requireNonNull(id, "id"), Objects.requireNonNull(siteId, "siteId"), slug,
				columnId, Objects.requireNonNull(publicationState, "publicationState"), authorId, version,
				createdBy, updatedBy, Objects.requireNonNull(createdAt, "createdAt"),
				Objects.requireNonNull(updatedAt, "updatedAt"), deletedAt);
	}

	/**
	 * 编辑结构字段（slug 与栏目）：线上状态不因编辑而改变。
	 * 只有携带的版本仍是当前版本才允许推进，否则抛出版本冲突（无自动合并）。
	 */
	public Article revise(String newSlug, Long newColumnId, long expectedVersion, long editorId,
			Instant editedAt) {
		requireVersion(expectedVersion);
		return new Article(id, siteId, validatedSlug(newSlug), newColumnId, publicationState, authorId,
				version + 1, createdBy, editorId, createdAt, Objects.requireNonNull(editedAt, "editedAt"),
				deletedAt);
	}

	/**
	 * 审核类动作不改变线上事实，也不碰 slug 与栏目，只推进聚合版本。
	 * 文章版本与 Revision 版本始终保持一致，前端因此可以只带一个 expectedVersion。
	 */
	public Article advanceVersion(long expectedVersion, long actorId, Instant changedAt) {
		requireVersion(expectedVersion);
		return new Article(id, siteId, slug, columnId, publicationState, authorId, version + 1, createdBy,
				actorId, createdAt, Objects.requireNonNull(changedAt, "changedAt"), deletedAt);
	}

	/**
	 * 自审自批禁令：提交者本人（以及文章作者）永远不能审这份内容。
	 * 放在领域对象上而不是权限校验里，因为权限映射可被编辑，这条不变式不行。
	 */
	public void requireIndependentReviewer(Revision revision, long reviewerId) {
		if (authorId == reviewerId || (revision.submittedBy() != null
				&& revision.submittedBy() == reviewerId)) {
			throw new SelfReviewForbiddenException();
		}
	}

	public void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new ArticleVersionConflictException(expectedVersion, version, updatedBy);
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
			throw new InvalidArticleDataException("slug", "SLUG_INVALID_FORMAT");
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
