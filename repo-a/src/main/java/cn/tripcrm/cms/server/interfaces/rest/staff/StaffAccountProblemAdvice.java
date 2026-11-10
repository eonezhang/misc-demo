package cn.tripcrm.cms.server.interfaces.rest.staff;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.staff.StaffAccountConflictException;
import cn.tripcrm.cms.server.application.staff.StaffAccountNotFoundException;
import cn.tripcrm.cms.server.domain.staff.StaffDomainException;
import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 平台账号与审计查询的错误体；字段级错误统一放在 errors 映射里。 */
@RestControllerAdvice
public class StaffAccountProblemAdvice {

	@ExceptionHandler(StaffDomainException.class)
	public ResponseEntity<ProblemDetail> handleStaffDomain(StaffDomainException ex) {
		return switch (ex) {
			case StaffDomainException.InvalidData invalid -> {
				ProblemDetail problem = ApiErrorCode.INVALID_STAFF_ACCOUNT.problem();
				problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
				yield ProblemResponses.of(problem);
			}
			case StaffDomainException.UsernameAlreadyExists _ ->
					ProblemResponses.of(ApiErrorCode.STAFF_USERNAME_CONFLICT);
			case StaffDomainException.PlatformPermissionNotGrantable _ -> {
				ProblemDetail problem = ApiErrorCode.INVALID_ROLE_PERMISSIONS.problem();
				problem.setProperty("errors", Map.of("permissions", "PLATFORM_PERMISSION_NOT_GRANTABLE"));
				yield ProblemResponses.of(problem);
			}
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
		ProblemDetail problem = ApiErrorCode.INVALID_STAFF_ACCOUNT.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(InvalidAuditLogQueryException.class)
	public ResponseEntity<ProblemDetail> invalidAuditLogQuery(InvalidAuditLogQueryException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_AUDIT_QUERY.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}
}
