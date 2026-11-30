package cn.tripcrm.cms.server.wechat.application.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

/**
 * 公众号的运维参数。appSecret 只来自部署环境变量；配置对象整体脱敏，禁止 println/日志输出密钥。
 */
@ConfigurationProperties(prefix = "cms.wechat")
public record WechatProperties(boolean enabled, String apiBaseUrl, Duration requestTimeout,
		Duration tokenTtl, int defaultPublishLimit, int jobBatchSize, int maxImageUploads,
		Duration jobLeaseDuration, int publishStatusBatchSize, int publishStatusConcurrency,
		Map<String, Account> accounts) {

	public WechatProperties {
		apiBaseUrl = apiBaseUrl == null || apiBaseUrl.isBlank() ? "https://api.weixin.qq.com" : apiBaseUrl;
		while (apiBaseUrl.endsWith("/")) {
			apiBaseUrl = apiBaseUrl.substring(0, apiBaseUrl.length() - 1);
		}
		requestTimeout = positive(requestTimeout, Duration.ofSeconds(10), "cms.wechat.request-timeout");
		tokenTtl = positive(tokenTtl, Duration.ofSeconds(7000), "cms.wechat.token-ttl");
		jobLeaseDuration = positive(jobLeaseDuration, Duration.ofSeconds(60), "cms.wechat.job-lease-duration");
		if (defaultPublishLimit <= 0) {
			defaultPublishLimit = 4;
		}
		if (jobBatchSize <= 0) {
			jobBatchSize = 5;
		}
		if (maxImageUploads <= 0) {
			maxImageUploads = 20;
		}
		if (publishStatusBatchSize <= 0) {
			publishStatusBatchSize = 20;
		}
		if (publishStatusConcurrency <= 0) {
			publishStatusConcurrency = 4;
		}
		if (jobLeaseDuration.compareTo(requestTimeout) <= 0) {
			throw new IllegalStateException("cms.wechat.job-lease-duration must exceed request-timeout");
		}
		accounts = accounts == null ? Map.of() : Map.copyOf(accounts);
	}

	private static Duration positive(Duration value, Duration fallback, String name) {
		if (value == null) {
			return fallback;
		}
		if (value.isZero() || value.isNegative()) {
			throw new IllegalStateException(name + " must be positive");
		}
		return value;
	}

	@Override
	public String toString() {
		return "WechatProperties[enabled=" + enabled + ", apiBaseUrl=" + apiBaseUrl
				+ ", accounts=[redacted]]";
	}

	/** 按站点码索引的部署级凭证；siteCode 必须与站点表里的编码一致。 */
	public record Account(String appId, String appSecret) {

		public Account {
			if (appId == null || appId.isBlank() || appSecret == null || appSecret.isBlank()) {
				throw new IllegalStateException("cms.wechat.accounts.* requires app-id and app-secret");
			}
		}

		@Override
		public String toString() {
			return "Account[appId=" + appId + ", appSecret=***]";
		}
	}
}
