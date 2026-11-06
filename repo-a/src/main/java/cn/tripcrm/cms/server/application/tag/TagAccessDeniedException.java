package cn.tripcrm.cms.server.application.tag;

/** 是本站成员，但角色不持有该动作所需的 Permission：403。 */
public class TagAccessDeniedException extends RuntimeException {

	public TagAccessDeniedException() {
		super("the staff account does not hold the permission required for this tag action");
	}
}
