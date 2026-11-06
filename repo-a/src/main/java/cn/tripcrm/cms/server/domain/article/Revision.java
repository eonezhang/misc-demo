package cn.tripcrm.cms.server.domain.article;

import java.time.Instant;
import java.util.Objects;

/**
 * 一篇文章正在被编辑的那份内容（GLOSSARY: Revision）。一篇文章同时最多一份，
 * 它是否上线与线上内容互不影响；本工单只产生草稿，审核阶段由工单 09 推进。
 * 不可变，且不含任何框架类型。
 */
public final class Revision {

	private final Long id;
	private final Long siteId;
	private final Long articleId;
	private final ArticleContent content;
	private final ReviewState reviewState;
	private final long version;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final long updatedBy;

	private Revision(Long id, Long siteId, Long articleId, ArticleContent content, ReviewState reviewState,
			long version, Instant createdAt, Instant updatedAt, long updatedBy) {
		this.id = id;
		this.siteId = siteId;
		this.articleId = articleId;
		this.content = content;
		this.reviewState = reviewState;
		this.version = version;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.updatedBy = updatedBy;
	}

	/** articleId 在插入文章之前还不知道；适配器落库后回填。 */
	public static Revision create(Long siteId, ArticleContent content, long authorId, Instant createdAt) {
		return new Revision(null, Objects.requireNonNull(siteId, "siteId"), null,
				Objects.requireNonNull(content, "content"), ReviewState.DRAFT, 1,
				Objects.requireNonNull(createdAt, "createdAt"), createdAt, authorId);
	}

	public static Revision stored(Long id, Long siteId, Long articleId, ArticleContent content,
			ReviewState reviewState, long version, Instant createdAt, Instant updatedAt, long updatedBy) {
		return new Revision(Objects.requireNonNull(id, "id"), siteId, articleId, content, reviewState, version,
				createdAt, updatedAt, updatedBy);
	}

	/**
	 * 保存一次编辑：待审与已通过的内容锁定，只有草稿与被打回的内容可写；
	 * 被打回的内容一旦编辑就回到草稿（重新提审前仍是草稿）。
	 */
	public Revision revise(ArticleContent newContent, long expectedVersion, long editorId,
			Instant editedAt) {
		if (expectedVersion != version) {
			throw new ArticleVersionConflictException(expectedVersion, version, updatedBy);
		}
		if (!reviewState.editable()) {
			throw new ArticleNotEditableException(reviewState);
		}
		ReviewState nextState = reviewState == ReviewState.REJECTED ? ReviewState.DRAFT : reviewState;
		return new Revision(id, siteId, articleId, Objects.requireNonNull(newContent, "content"), nextState,
				version + 1, createdAt, Objects.requireNonNull(editedAt, "editedAt"), editorId);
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
