package cn.tripcrm.cms.server.wechat.application.error;

/** 微信返回非 0 errcode 时的统一异常；只携带分类与安全描述，绝不携带 token 或原始响应体。 */
public final class WechatUpstreamException extends RuntimeException {

	private final WechatUpstreamError kind;
	private final int errCode;

	public WechatUpstreamException(WechatUpstreamError kind, int errCode, String safeMessage) {
		super(safeMessage);
		this.kind = kind;
		this.errCode = errCode;
	}

	public WechatUpstreamException(WechatUpstreamError kind, String safeMessage) {
		this(kind, 0, safeMessage);
	}

	public WechatUpstreamError kind() {
		return kind;
	}

	public int errCode() {
		return errCode;
	}
}
