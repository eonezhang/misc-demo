package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.staff.RoleNotFoundException;
import cn.tripcrm.cms.server.application.staff.UnknownPermissionException;
import cn.tripcrm.cms.server.domain.staff.PlatformPermissionNotGrantableException;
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

	@ExceptionHandler(PlatformPermissionNotGrantableException.class)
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
