package cn.tripcrm.cms.server.application.site;

/** 是本站成员，但角色不持有 staffAccount:manage：看得到站点，改不了成员。 */
public class SiteMembershipAccessDeniedException extends RuntimeException {

	public SiteMembershipAccessDeniedException() {
		super("the site role does not hold staffAccount:manage");
	}
}
