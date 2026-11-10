package cn.tripcrm.cms.server.column.application;

import cn.tripcrm.cms.server.common.security.SiteAccessDeniedException;

/** 本站成员的角色不持有 column:manage：403，与 404（不是本站成员）严格区分。 */
public class ColumnAccessDeniedException extends SiteAccessDeniedException {

	public ColumnAccessDeniedException() {
		super("the role of this member does not hold column:manage");
	}
}
