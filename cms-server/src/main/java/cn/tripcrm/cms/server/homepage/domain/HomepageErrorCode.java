package cn.tripcrm.cms.server.homepage.domain;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 首页版式模块错误码。 */
public enum HomepageErrorCode implements ErrorCode {

	INVALID_HOMEPAGE_LAYOUT(400),
	HOMEPAGE_VERSION_CONFLICT(409, "currentVersion", "lastModifiedBy");

	private final int httpStatus;
	private final List<String> messageArgNames;

	HomepageErrorCode(int httpStatus, String... messageArgNames) {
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
