package cn.tripcrm.cms.server.common.error;

import java.util.List;

/** 横切业务与框架兜底错误码（认证、授权、参数格式与通用 HTTP 错误）。 */
public enum CommonErrorCode implements ErrorCode {

	AUTHENTICATION_REQUIRED(401),
	BAD_CREDENTIALS(401),
	ACCOUNT_DISABLED(401),
	LOGIN_LOCKED(429),
	MALFORMED_REQUEST_BODY(400),
	FORBIDDEN(403),
	INVALID_REQUEST(400),
	INVALID_PARAMETER(400, "parameter"),
	METHOD_NOT_ALLOWED(405, "method"),
	UNSUPPORTED_MEDIA_TYPE(415, "contentType"),
	NOT_FOUND(404),
	INTERNAL_ERROR(500);

	private final int httpStatus;
	private final List<String> messageArgNames;

	CommonErrorCode(int httpStatus, String... messageArgNames) {
		this.httpStatus = httpStatus;
		this.messageArgNames = List.of(messageArgNames);
	}

	@Override
	public String code() {
		return name();
	}

	@Override
	public int httpStatus() {
		return httpStatus;
	}

	@Override
	public List<String> messageArgNames() {
		return messageArgNames;
	}
}
