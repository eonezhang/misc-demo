package cn.tripcrm.cms.server.domain.article;

/**
 * 已上线或已通过的内容禁止直接删除：删除会让线上内容凭空消失，必须先撤回。
 * 未上线且未通过的草稿与已撤回内容可以软删，软删是终态。
 */
public class ArticleDeletionNotAllowedException extends RuntimeException {

	private final Long articleId;
	private final String slug;
	private final PublicationState publicationState;
	private final ReviewState reviewState;

	public ArticleDeletionNotAllowedException(Long articleId, String slug, PublicationState publicationState,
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
