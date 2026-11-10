package cn.tripcrm.cms.server.interfaces.rest.homepage;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.homepage.HomepageConflictException;
import cn.tripcrm.cms.server.domain.homepage.HomepageDomainException;
import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 首页版式的错误体：字段级规则错误用 400，版本落后用 409 并带当前版本与修改人。 */
@RestControllerAdvice
public class HomepageProblemAdvice {

	@ExceptionHandler(HomepageDomainException.InvalidLayout.class)
	public ResponseEntity<ProblemDetail> invalidLayout(HomepageDomainException.InvalidLayout invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_HOMEPAGE_LAYOUT.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(HomepageConflictException.class)
	public ResponseEntity<ProblemDetail> versionConflict(HomepageConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.HOMEPAGE_VERSION_CONFLICT.problem();
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}
}
