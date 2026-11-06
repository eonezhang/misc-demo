package cn.tripcrm.cms.server.domain.article;

/**
 * 这份内容此刻不允许执行该审核动作：例如对已在待审的内容再次提审，或审核一份并未送审的内容。
 * 失败原因是状态机，不是版本号；两人同时审核的冲突仍由版本号表达。
 */
public class ReviewTransitionNotAllowedException extends RuntimeException {

	private final String action;
	private final ReviewState reviewState;

	public ReviewTransitionNotAllowedException(String action, ReviewState reviewState) {
		super("cannot " + action + " a revision in " + reviewState);
		this.action = action;
		this.reviewState = reviewState;
	}

	public String action() {
		return action;
	}

	public ReviewState reviewState() {
		return reviewState;
	}
}
