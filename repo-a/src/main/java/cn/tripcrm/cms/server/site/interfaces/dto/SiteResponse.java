package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.site.domain.Site;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** 后台视角的一个站点：含启停状态，供 SUPER_ADMIN 列站与改开关。 */
@Schema(description = "后台站点信息响应")
public record SiteResponse(
		@Schema(description = "站点标识码", example = "tech-blog")
		String siteCode,
		@Schema(description = "站点名称", example = "技术博客")
		String name,
		@Schema(description = "是否启用", example = "true")
		boolean enabled,
		@Schema(description = "创建时间 (UTC)")
		Instant createdAt) {

	public static SiteResponse of(Site site) {
		return new SiteResponse(site.siteCode(), site.name(), site.enabled(), site.createdAt());
	}
}
