package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import cn.tripcrm.cms.server.staff.application.RoleNotFoundException;
import cn.tripcrm.cms.server.staff.application.UnknownPermissionException;
import cn.tripcrm.cms.server.staff.domain.StaffDomainException;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 全局角色到权限映射的错误体。 */
@RestControllerAdvice
public class RoleProblemAdvice {

	@ExceptionHandler(UnknownPermissionException.class)
	public ResponseEntity<ProblemDetail> unknownPermission() {
		return fieldViolation("UNKNOWN_PERMISSION");
	}

	@ExceptionHandler(StaffDomainException.PlatformPermissionNotGrantable.class)
	public ResponseEntity<ProblemDetail> platformPermissionNotGrantable() {
		return fieldViolation("PLATFORM_PERMISSION_NOT_GRANTABLE");
	}

	@ExceptionHandler(InvalidRolePermissionRequestException.class)
	public ResponseEntity<ProblemDetail> invalidRolePermissionRequest(InvalidRolePermissionRequestException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_ROLE_PERMISSIONS.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(RoleNotFoundException.class)
	public ResponseEntity<ProblemDetail> roleNotFound() {
		return ProblemResponses.of(ApiErrorCode.ROLE_NOT_FOUND);
	}

	private ResponseEntity<ProblemDetail> fieldViolation(String code) {
		ProblemDetail problem = ApiErrorCode.INVALID_ROLE_PERMISSIONS.problem();
		problem.setProperty("errors", Map.of("permissions", code));
		return ProblemResponses.of(problem);
	}
}
