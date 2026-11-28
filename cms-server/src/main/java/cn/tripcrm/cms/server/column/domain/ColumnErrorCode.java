package cn.tripcrm.cms.server.column.domain;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 栏目树与导航模块错误码。 */
public enum ColumnErrorCode implements ErrorCode {

	INVALID_COLUMN_REQUEST(400),
	COLUMN_TREE_TOO_DEEP(400, "maxDepth"),
	COLUMN_CODE_CONFLICT(409),
	COLUMN_NOT_FOUND(404),
	COLUMN_VERSION_CONFLICT(409, "columnId", "currentVersion", "lastModifiedBy"),
	COLUMN_HAS_CHILDREN(409),
	COLUMN_HAS_ARTICLES(409);

	private final int httpStatus;
	private final List<String> messageArgNames;

	ColumnErrorCode(int httpStatus, String... messageArgNames) {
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
