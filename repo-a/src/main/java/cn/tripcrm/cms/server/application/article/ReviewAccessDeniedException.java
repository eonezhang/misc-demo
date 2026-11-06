package cn.tripcrm.cms.server.application.article;

/**
 * 缺少审核相关权限（approve / reject / reviewRecord:read）。它是通用的文章拒绝的子类型，
 * 因此共用同一个 403 错误体，只是内部语义更明确。
 */
public class ReviewAccessDeniedException extends ArticleAccessDeniedException {

	public ReviewAccessDeniedException() {
		super("the staff account does not hold the permission required for this review action");
	}
}
