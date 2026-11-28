package cn.tripcrm.cms.server.tag.domain;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 标签词表模块错误码。 */
public enum TagErrorCode implements ErrorCode {

	INVALID_TAG_REQUEST(400),
	TAG_NOT_FOUND(404),
	TAG_NAME_CONFLICT(409),
	TAG_VERSION_CONFLICT(409, "tagId", "currentVersion", "lastModifiedBy"),
	TAG_HAS_REFERENCES(409),
	TAG_DEACTIVATED(409);

	private final int httpStatus;
	private final List<String> messageArgNames;

	TagErrorCode(int httpStatus, String... messageArgNames) {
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
