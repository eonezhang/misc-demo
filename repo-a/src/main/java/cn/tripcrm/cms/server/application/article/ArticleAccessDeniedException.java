package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.application.security.SiteAccessDeniedException;

/** 是本站成员但不持有必需的权限（例如改别人的草稿）：403，而不是 404。 */
public class ArticleAccessDeniedException extends SiteAccessDeniedException {

	public ArticleAccessDeniedException() {
		this("the staff account does not hold the permission required for this article action");
	}

	protected ArticleAccessDeniedException(String message) {
		super(message);
	}
}
