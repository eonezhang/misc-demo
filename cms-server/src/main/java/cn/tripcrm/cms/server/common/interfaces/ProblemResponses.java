package cn.tripcrm.cms.server.common.interfaces;

import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.util.Map;

/** 统一的 problem+json 响应构造：只做 HTTP 映射，不含业务判断。 */
public final class ProblemResponses {

	private ProblemResponses() {
	}

	public static ResponseEntity<ProblemDetail> of(ApiErrorCode code) {
		return of(code.problem());
	}

	public static ResponseEntity<ProblemDetail> fieldError(ApiErrorCode code, String field, String errorCode) {
		ProblemDetail problem = code.problem();
		problem.setProperty("errors", Map.of(field, errorCode));
		return of(problem);
	}

	public static ResponseEntity<ProblemDetail> of(ProblemDetail problem) {
		return ResponseEntity.status(problem.getStatus())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(problem);
	}
}
