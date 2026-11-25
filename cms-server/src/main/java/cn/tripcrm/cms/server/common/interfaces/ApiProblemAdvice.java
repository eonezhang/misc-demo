package cn.tripcrm.cms.server.common.interfaces;

import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import cn.tripcrm.cms.server.common.security.LoginLockedException;
import cn.tripcrm.cms.server.common.security.SiteAccessDeniedException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 全局横切错误体：登录认证、请求体格式损坏与统一的站点权限拒绝（403）。 */
@RestControllerAdvice
public class ApiProblemAdvice {

	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<ProblemDetail> badCredentials() {
		return ProblemResponses.of(ApiErrorCode.BAD_CREDENTIALS);
	}

	@ExceptionHandler(DisabledException.class)
	public ResponseEntity<ProblemDetail> accountDisabled() {
		return ProblemResponses.of(ApiErrorCode.ACCOUNT_DISABLED);
	}

	@ExceptionHandler(LoginLockedException.class)
	public ResponseEntity<ProblemDetail> loginLocked() {
		return ProblemResponses.of(ApiErrorCode.LOGIN_LOCKED);
	}

	/** 读不出 JSON 时不回显提交内容：默认错误体把 payload 片段写进 message，登录请求里那就是明文密码。 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ProblemDetail> malformedRequestBody() {
		return ProblemResponses.of(ApiErrorCode.MALFORMED_REQUEST_BODY);
	}

	@ExceptionHandler(SiteAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> siteAccessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}
}
