package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 前台入口：只证明这个站点存在，不暴露启停等后台状态。 */
@Schema(description = "前台站点公开信息响应")
public record PublicSiteResponse(
		@Schema(description = "站点标识码", example = "tech-blog")
		String siteCode,
		@Schema(description = "站点名称", example = "技术博客")
		String name) {
}
