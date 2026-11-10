package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import cn.tripcrm.cms.server.domain.site.Site;

import java.time.Instant;

/** 后台视角的一个站点：含启停状态，供 SUPER_ADMIN 列站与改开关。 */
public record SiteResponse(String siteCode, String name, boolean enabled, Instant createdAt) {

	public static SiteResponse of(Site site) {
		return new SiteResponse(site.siteCode(), site.name(), site.enabled(), site.createdAt());
	}
}
