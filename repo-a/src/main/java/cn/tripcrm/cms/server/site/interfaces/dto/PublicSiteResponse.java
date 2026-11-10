package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.site.domain.Site;

/** 前台入口：只证明这个站点存在，不暴露启停等后台状态。 */
public record PublicSiteResponse(String siteCode, String name) {

	public static PublicSiteResponse of(Site site) {
		return new PublicSiteResponse(site.siteCode(), site.name());
	}
}
