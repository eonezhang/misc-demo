package cn.tripcrm.cms.server.domain.article;

/**
 * 这份内容此刻不可编辑：待审的内容锁定，已通过的内容已冻结。
 * 作者要改，只能等审核人打回（或撤回提交）。
 */
public class ArticleNotEditableException extends RuntimeException {

	private final ReviewState reviewState;

	public ArticleNotEditableException(ReviewState reviewState) {
		super("a revision in " + reviewState + " cannot be edited");
		this.reviewState = reviewState;
	}

	public ReviewState reviewState() {
		return reviewState;
	}
}
