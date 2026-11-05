package cn.tripcrm.cms.server.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * CORS 允许来源白名单，只从环境变量注入（CMS_CORS_ALLOWED_ORIGINS，逗号分隔）。
 * 白名单为空时代表"不放行任何跨源请求"，绝不退化成通配符。
 */
@ConfigurationProperties(prefix = "cms.security.cors")
public record CorsProperties(List<String> allowedOrigins) {

	public CorsProperties {
		allowedOrigins = allowedOrigins == null ? List.of()
				: allowedOrigins.stream().map(String::trim).filter(origin -> !origin.isBlank()).toList();
	}
}
