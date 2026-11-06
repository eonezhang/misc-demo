package cn.tripcrm.cms.server.domain.article;

/**
 * 文章此刻不允许执行该线上动作：例如撤回一篇并未上线的内容。
 * 失败原因是线上状态机，不是版本号；两人同时操作的冲突仍由版本号表达。
 */
public class PublicationTransitionNotAllowedException extends RuntimeException {

	private final String action;
	private final PublicationState publicationState;

	public PublicationTransitionNotAllowedException(String action, PublicationState publicationState) {
		super("cannot " + action + " an article in " + publicationState);
		this.action = action;
		this.publicationState = publicationState;
	}

	public String action() {
		return action;
	}

	public PublicationState publicationState() {
		return publicationState;
	}
}
