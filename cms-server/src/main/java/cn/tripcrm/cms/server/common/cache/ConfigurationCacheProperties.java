package cn.tripcrm.cms.server.common.cache;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** 配置类缓存运维参数。 */
@ConfigurationProperties(prefix = "cms.cache")
public record ConfigurationCacheProperties(Duration configurationTtl) {

	public ConfigurationCacheProperties {
		if (configurationTtl == null) {
			configurationTtl = Duration.ofSeconds(60);
		} else if (configurationTtl.isZero() || configurationTtl.isNegative()) {
			throw new IllegalStateException("cms.cache.configuration-ttl must be positive");
		}
	}
}
