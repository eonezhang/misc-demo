package cn.tripcrm.cms.server.article.application;

/**
 * 409 的响应体要给前端看：对方把版本推到哪了、最后是谁改的。
 * 领域只知道账号 id，用户名在应用层补上。
 */
public class ArticleConflictException extends RuntimeException {

	private final Long articleId;
	private final long currentVersion;
	private final String lastModifiedBy;

	public ArticleConflictException(Long articleId, long currentVersion, String lastModifiedBy) {
		super("article " + articleId + " is already at version " + currentVersion);
		this.articleId = articleId;
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public Long articleId() {
		return articleId;
	}

	public long currentVersion() {
		return currentVersion;
	}

	public String lastModifiedBy() {
		return lastModifiedBy;
	}
}
