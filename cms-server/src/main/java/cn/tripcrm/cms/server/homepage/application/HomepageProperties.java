package cn.tripcrm.cms.server.homepage.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** 前台首页聚合运维参数。 */
@ConfigurationProperties(prefix = "cms.homepage")
public record HomepageProperties(Duration aggregationTimeout) {

	public HomepageProperties {
		if (aggregationTimeout == null) {
			aggregationTimeout = Duration.ofSeconds(2);
		} else if (aggregationTimeout.isZero() || aggregationTimeout.isNegative()) {
			throw new IllegalStateException("cms.homepage.aggregation-timeout must be positive");
		}
	}
}
