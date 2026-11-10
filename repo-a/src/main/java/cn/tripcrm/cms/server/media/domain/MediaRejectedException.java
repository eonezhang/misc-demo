package cn.tripcrm.cms.server.media.domain;

/**
 * 一次上传被拒绝。Reason 是领域侧的机器可读原因，由接口层 advice 翻译成统一 problem+json 的 code；
 * 领域不认识 HTTP 状态码，也不认识错误码枚举。
 */
public final class MediaRejectedException extends MediaDomainException {

	public enum Reason {
		INVALID_FILENAME,
		UNSUPPORTED_TYPE,
		WEBP_NOT_ALLOWED,
		EMPTY,
		DECODE_FAILED,
		THUMBNAIL_FAILED,
		SIGNATURE_MISMATCH,
		TOO_LARGE,
		STORAGE_ERROR
	}

	private final Reason reason;
	private final String detail;

	public MediaRejectedException(Reason reason) {
		this(reason, null);
	}

	public MediaRejectedException(Reason reason, String detail) {
		super("media rejected: " + reason + (detail == null ? "" : " (" + detail + ")"));
		this.reason = reason;
		this.detail = detail;
	}

	public Reason reason() {
		return reason;
	}

	public String detail() {
		return detail;
	}
}
