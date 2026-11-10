package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.site.SiteMemberNotFoundException;
import cn.tripcrm.cms.server.application.site.SiteMembershipAccessDeniedException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 站点成员端点的错误体：非成员 404，成员但无权限 403。 */
@RestControllerAdvice
public class SiteMembershipProblemAdvice {

	@ExceptionHandler(SiteMembershipAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> membershipAccessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}

	@ExceptionHandler(SiteMemberNotFoundException.class)
	public ResponseEntity<ProblemDetail> memberNotFound() {
		return ProblemResponses.of(ApiErrorCode.MEMBER_NOT_FOUND);
	}

	@ExceptionHandler(InvalidSiteMembershipRequestException.class)
	public ResponseEntity<ProblemDetail> invalidSiteMembership(InvalidSiteMembershipRequestException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_SITE_MEMBERSHIP.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}
}
