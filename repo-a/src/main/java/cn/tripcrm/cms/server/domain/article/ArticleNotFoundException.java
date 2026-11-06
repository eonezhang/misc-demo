package cn.tripcrm.cms.server.domain.article;

/** 本站点下没有这篇文章：与站点不存在一样按 404 处理，不泄露别的站点是否有这篇。 */
public class ArticleNotFoundException extends RuntimeException {

	private final Long articleId;

	public ArticleNotFoundException(Long articleId) {
		super("article " + articleId + " does not exist in this site");
		this.articleId = articleId;
	}

	public Long articleId() {
		return articleId;
	}
}
