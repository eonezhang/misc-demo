package cn.tripcrm.cms.server.application.site;

import cn.tripcrm.cms.server.application.security.SiteAccessDeniedException;

/** 是本站成员，但角色不持有 staffAccount:manage：看得到站点，改不了成员。 */
public class SiteMembershipAccessDeniedException extends SiteAccessDeniedException {

	public SiteMembershipAccessDeniedException() {
		super("the site role does not hold staffAccount:manage");
	}
}
