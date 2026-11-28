package cn.tripcrm.cms.server.staff.domain;

import cn.tripcrm.cms.server.common.error.ErrorCode;

import java.util.List;

/** 员工账号、角色权限与审计查询模块错误码。 */
public enum StaffErrorCode implements ErrorCode {

	INVALID_ROLE_PERMISSIONS(400),
	ROLE_NOT_FOUND(404),
	INVALID_STAFF_ACCOUNT(400),
	STAFF_USERNAME_CONFLICT(409),
	STAFF_ACCOUNT_NOT_FOUND(404),
	STAFF_ACCOUNT_VERSION_CONFLICT(409, "currentVersion", "lastModifiedBy"),
	INVALID_AUDIT_QUERY(400);

	private final int httpStatus;
	private final List<String> messageArgNames;

	StaffErrorCode(int httpStatus, String... messageArgNames) {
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
