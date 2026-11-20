package cn.tripcrm.cms.server.article.application;

/** 文章没有活动 Revision 可比（线上内容已生效、下一版尚未开始）：409 ARTICLE_DIFF_NOT_AVAILABLE。 */
public class ArticleDiffNotAvailableException extends RuntimeException {

	public ArticleDiffNotAvailableException() {
		super("the article has no active revision to compare with its published version");
	}
}
