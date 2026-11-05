package cn.tripcrm.cms.server.application.column;

/** 本站成员的角色不持有 column:manage：403，与 404（不是本站成员）严格区分。 */
public class ColumnAccessDeniedException extends RuntimeException {

	public ColumnAccessDeniedException() {
		super("the role of this member does not hold column:manage");
	}
}
