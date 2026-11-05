package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 登录失败从 controller 抛出，走 MVC 异常解析，因此错误体与过滤器层的 401 同形。 */
@RestControllerAdvice
public class ApiProblemAdvice {

	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<ProblemDetail> badCredentials() {
		return problem(ApiErrorCode.BAD_CREDENTIALS);
	}

	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<ProblemDetail> accountDisabled() {
		return problem(ApiErrorCode.ACCOUNT_DISABLED);
	}

	private static ResponseEntity<ProblemDetail> problem(ApiErrorCode code) {
		return ResponseEntity.status(code.status())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(code.problem());
	}
}
