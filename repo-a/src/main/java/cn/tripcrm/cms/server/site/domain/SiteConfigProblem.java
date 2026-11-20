package cn.tripcrm.cms.server.site.domain;

/**
 * 配置校验失败的字段级机器可读码：前端按码本地化，不解析文案。
 * 名即契约，改名等于改公开错误码。
 */
public enum SiteConfigProblem {

	VALUE_REQUIRED,
	VALUE_TOO_LONG,
	VALUE_TYPE_MISMATCH,
	URL_MUST_USE_HTTPS,
	URL_MUST_NOT_END_WITH_SLASH,
	URL_CONTAINS_UNSAFE_CHARACTER,
	TAG_LIMIT_OUT_OF_RANGE,
	SUMMARY_LIMIT_NOT_POSITIVE,
	UNKNOWN_TIMEZONE
}
