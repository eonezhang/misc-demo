package cn.tripcrm.cms.server.domain.article;

/** 本站点下没有这篇文章：与站点不存在一样按 404 处理，不泄露别的站点是否有这篇。 */
public class ArticleNotFoundException extends RuntimeException {

	private final Long articleId;
	private final String slug;

	public ArticleNotFoundException(Long articleId) {
		super("article " + articleId + " does not exist in this site");
		this.articleId = articleId;
		this.slug = null;
	}

	/** 前台按 slug 读取未上线、已撤回或已软删的文章：对外与"不存在"是同一件事。 */
	public ArticleNotFoundException(String slug) {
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
