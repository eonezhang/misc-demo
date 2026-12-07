package cn.tripcrm.cms.server.rbac.domain.error;

import cn.tripcrm.cms.server.common.error.ErrorCode;

public enum RbacErrorCode implements ErrorCode {

	INVALID_RBAC_ROLE(400),
	INVALID_ROLE_PERMISSIONS(400),
	INVALID_RBAC_ASSIGNMENT(400),
	BUILT_IN_ROLE_DELETE_FORBIDDEN(409),
	RBAC_ROLE_NOT_FOUND(404),
	RBAC_ROLE_CODE_CONFLICT(409),
	RBAC_ROLE_VERSION_CONFLICT(409),
	RBAC_ROLE_IN_USE(409),
	RBAC_MEMBERSHIP_VERSION_CONFLICT(409);

	private final int httpStatus;

	RbacErrorCode(int httpStatus) {
		this.httpStatus = httpStatus;
	}

	@Override
	public String code() {
		return name();
	}

	@Override
	public int httpStatus() {
		return httpStatus;
	}
}