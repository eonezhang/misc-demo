package cn.tripcrm.cms.server.wechat.application.error;

/** HTTP 传输失败；超时与非超时分开，决定写操作落 UNKNOWN 还是 FAILED。 */
public final class WechatTransportException extends RuntimeException {

	private final boolean timeout;

	public WechatTransportException(String message, boolean timeout, Throwable cause) {
		super(message, cause);
		this.timeout = timeout;
	}

	public boolean timeout() {
		return timeout;
	}
}
