package cn.tripcrm.cms.server.wechat.application.error;

import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;

/**
 * 微信 errcode 的分类。鉴权/配额/内容属于确定性失败；传输与超时决定任务进 FAILED 还是 UNKNOWN。
 */
public enum WechatUpstreamError {

	AUTH(WechatErrorCode.WECHAT_ACCOUNT_NOT_CONFIGURED),
	FREQUENCY(WechatErrorCode.WECHAT_PUBLISH_QUOTA_EXCEEDED),
	CONTENT(WechatErrorCode.WECHAT_CONTENT_INVALID),
	UNAVAILABLE(WechatErrorCode.WECHAT_UPSTREAM_UNAVAILABLE),
	TIMEOUT(WechatErrorCode.WECHAT_UPSTREAM_TIMEOUT);

	private final WechatErrorCode errorCode;

	WechatUpstreamError(WechatErrorCode errorCode) {
		this.errorCode = errorCode;
	}

	public WechatErrorCode errorCode() {
		return errorCode;
	}

	public static WechatUpstreamError ofErrCode(int code) {
		return switch (code) {
			case 40001, 40013, 40014, 40125, 40164, 42001, 48001 -> AUTH;
			case 45009, 45011 -> FREQUENCY;
			default -> CONTENT;
		};
	}
}
