package cn.tripcrm.cms.server.wechat.domain.value;

/** 公众号侧内容的两种来源；它们使用不同的接口、不同的外部 ID 命名空间。 */
public enum WechatRemoteSource {

	DRAFT, PUBLISHED;

	public static WechatRemoteSource of(String value) {
		return value == null || value.isBlank() ? null : WechatRemoteSource.valueOf(value.strip().toUpperCase());
	}
}
