package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import cn.tripcrm.cms.server.staff.application.StaffAccountConflictException;
import cn.tripcrm.cms.server.staff.application.StaffAccountNotFoundException;
import cn.tripcrm.cms.server.staff.domain.StaffDomainException;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 平台账号与审计查询的错误体；字段级错误统一放在 errors 映射里。 */
@RestControllerAdvice
public class StaffAccountProblemAdvice {

	@ExceptionHandler(StaffDomainException.class)
	public ResponseEntity<ProblemDetail> handleStaffDomain(StaffDomainException ex) {
		return switch (ex) {
			case StaffDomainException.InvalidData invalid ->
					ProblemResponses.fieldError(ApiErrorCode.INVALID_STAFF_ACCOUNT, invalid.field(), invalid.code());
			case StaffDomainException.UsernameAlreadyExists _ ->
					ProblemResponses.of(ApiErrorCode.STAFF_USERNAME_CONFLICT);
			case StaffDomainException.PlatformPermissionNotGrantable _ ->
					ProblemResponses.fieldError(ApiErrorCode.INVALID_ROLE_PERMISSIONS, "permissions",
							"PLATFORM_PERMISSION_NOT_GRANTABLE");
		};
	}

	@ExceptionHandler(StaffAccountNotFoundException.class)
	public ResponseEntity<ProblemDetail> staffAccountNotFound() {
		return ProblemResponses.of(ApiErrorCode.STAFF_ACCOUNT_NOT_FOUND);
	}

	@ExceptionHandler(StaffAccountConflictException.class)
	public ResponseEntity<ProblemDetail> staffAccountConflict(StaffAccountConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.STAFF_ACCOUNT_VERSION_CONFLICT.problem();
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(InvalidStaffAccountRequestException.class)
	public ResponseEntity<ProblemDetail> invalidStaffAccountRequest(InvalidStaffAccountRequestException invalid) {
		return ProblemResponses.fieldError(ApiErrorCode.INVALID_STAFF_ACCOUNT, invalid.field(), invalid.code());
	}

	@ExceptionHandler(InvalidAuditLogQueryException.class)
	public ResponseEntity<ProblemDetail> invalidAuditLogQuery(InvalidAuditLogQueryException invalid) {
		return ProblemResponses.fieldError(ApiErrorCode.INVALID_AUDIT_QUERY, invalid.field(), invalid.code());
	}
}
