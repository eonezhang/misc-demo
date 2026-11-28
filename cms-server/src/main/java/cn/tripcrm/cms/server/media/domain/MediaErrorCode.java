package cn.tripcrm.cms.server.media.domain;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 媒体库模块错误码。 */
public enum MediaErrorCode implements ErrorCode {

	INVALID_MEDIA_REQUEST(400),
	MEDIA_TYPE_NOT_ALLOWED(400, "reason", "extension"),
	MEDIA_DECODE_FAILED(400),
	MEDIA_THUMBNAIL_FAILED(400),
	MEDIA_SIGNATURE_MISMATCH(400),
	MEDIA_TOO_LARGE(413),
	MEDIA_STORAGE_ERROR(500),
	MEDIA_NOT_FOUND(404),
	MEDIA_HAS_REFERENCES(409);

	private final int httpStatus;
	private final List<String> messageArgNames;

	MediaErrorCode(int httpStatus, String... messageArgNames) {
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
