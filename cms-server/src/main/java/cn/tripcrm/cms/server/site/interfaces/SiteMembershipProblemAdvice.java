package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import cn.tripcrm.cms.server.site.application.SiteMemberNotFoundException;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 站点成员端点的错误体：非成员 404，成员但无权限 403。 */
@RestControllerAdvice
public class SiteMembershipProblemAdvice {

	@ExceptionHandler(SiteMemberNotFoundException.class)
	public ResponseEntity<ProblemDetail> memberNotFound() {
		return ProblemResponses.of(ApiErrorCode.MEMBER_NOT_FOUND);
	}

	@ExceptionHandler(InvalidSiteMembershipRequestException.class)
	public ResponseEntity<ProblemDetail> invalidSiteMembership(InvalidSiteMembershipRequestException invalid) {
		return ProblemResponses.fieldError(ApiErrorCode.INVALID_SITE_MEMBERSHIP, invalid.field(), invalid.code());
	}
}
