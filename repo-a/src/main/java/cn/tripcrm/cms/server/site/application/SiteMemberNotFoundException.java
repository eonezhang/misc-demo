package cn.tripcrm.cms.server.site.application;

/** 目标账号不是本站成员（或已被移出）：删除与调整都回 404。 */
public class SiteMemberNotFoundException extends RuntimeException {

	public SiteMemberNotFoundException(Long staffAccountId) {
		super("no such site member: " + staffAccountId);
	}
}
