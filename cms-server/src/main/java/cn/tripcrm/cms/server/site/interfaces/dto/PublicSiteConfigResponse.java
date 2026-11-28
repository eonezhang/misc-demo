package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/**
 * 公开读配置：values 给十二个键的当前值（缺失为 null，集合键为 []），
 * configured 给出"是否已配置"，供前台决定 canonical 与 og:url 是否输出。
 * 两个映射都含全部十二个键，形状稳定，前端不用按缺失分支处理。
 */
@Schema(description = "前台站点配置响应")
public record PublicSiteConfigResponse(
		@Schema(description = "站点标识码", example = "tech-blog")
		String siteCode,
		@Schema(description = "十二项配置键值映射")
		Map<String, Object> values,
		@Schema(description = "各项配置是否已被配置")
		Map<String, Boolean> configured) {
}
