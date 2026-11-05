package cn.tripcrm.cms.server.domain.site;

/** siteCode 全局唯一，重复建站被拒（ADR-0001）。 */
public class SiteAlreadyExistsException extends RuntimeException {

	public SiteAlreadyExistsException(String siteCode) {
		super("a site with this siteCode already exists: " + siteCode);
	}
}
