package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 后台读配置：十二个键一个不少，未配置的也在列表里（version 0）。 */
@Schema(description = "后台站点配置完整列表响应")
public record SiteConfigResponse(
		@Schema(description = "站点标识码", example = "tech-blog")
		String siteCode,
		@Schema(description = "全部十二项配置项列表")
		List<SiteConfigItemResponse> items) {
}
