package cn.tripcrm.cms.server.site.domain;

/** 按标识找不到站点（后台启停用）。公开接口对未知与停用统一 404，不区分。 */
public class SiteNotFoundException extends RuntimeException {

	public SiteNotFoundException(String siteCode) {
		super("no site with this siteCode: " + siteCode);
	}
}
