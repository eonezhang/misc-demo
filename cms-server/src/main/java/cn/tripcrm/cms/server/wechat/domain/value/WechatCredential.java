package cn.tripcrm.cms.server.wechat.domain.value;

import java.util.Objects;

/**
 * 一组公众号凭证，只从部署配置构造。重写 toString 保证密钥永远不会因为日志、异常或调试输出泄露。
 */
public record WechatCredential(String appId, String appSecret) {

	public WechatCredential {
		Objects.requireNonNull(appId, "appId");
		Objects.requireNonNull(appSecret, "appSecret");
		if (appId.isBlank() || appSecret.isBlank()) {
			throw new IllegalArgumentException("wechat credential must not be blank");
		}
	}

	@Override
	public String toString() {
		return "WechatCredential[appId=" + appId + ", appSecret=***]";
	}
}
