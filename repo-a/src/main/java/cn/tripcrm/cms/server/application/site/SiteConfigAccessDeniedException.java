package cn.tripcrm.cms.server.application.site;

/** 是本站成员，但角色不持有 siteConfig:manage：读得到、写不了（403，不是 404）。 */
public class SiteConfigAccessDeniedException extends RuntimeException {

	public SiteConfigAccessDeniedException() {
		super("the site role does not hold siteConfig:manage");
	}
}
