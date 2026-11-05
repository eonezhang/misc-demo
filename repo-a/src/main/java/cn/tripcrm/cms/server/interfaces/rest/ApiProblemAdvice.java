package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.site.SiteConfigAccessDeniedException;
import cn.tripcrm.cms.server.application.site.SiteConfigConflictException;
import cn.tripcrm.cms.server.domain.site.InvalidSiteConfigValueException;
import cn.tripcrm.cms.server.domain.site.InvalidSiteDataException;
import cn.tripcrm.cms.server.domain.site.SiteAlreadyExistsException;
import cn.tripcrm.cms.server.domain.site.SiteNotFoundException;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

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

	/** 读不出 JSON 时不回显提交内容：默认错误体把 payload 片段写进 message，登录请求里那就是明文密码。 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ProblemDetail> malformedRequestBody() {
		return problem(ApiErrorCode.MALFORMED_REQUEST_BODY);
	}

	@ExceptionHandler(InvalidSiteDataException.class)
	public ResponseEntity<ProblemDetail> invalidSite() {
		return problem(ApiErrorCode.INVALID_SITE_REQUEST);
	}

	@ExceptionHandler(InvalidSiteToggleException.class)
	public ResponseEntity<ProblemDetail> invalidSiteToggle() {
		return problem(ApiErrorCode.INVALID_SITE_TOGGLE);
	}

	@ExceptionHandler(SiteAlreadyExistsException.class)
	public ResponseEntity<ProblemDetail> siteAlreadyExists() {
		return problem(ApiErrorCode.SITE_CODE_CONFLICT);
	}

	@ExceptionHandler(SiteNotFoundException.class)
	public ResponseEntity<ProblemDetail> siteNotFound() {
		return problem(ApiErrorCode.SITE_NOT_FOUND);
	}

	/** 字段级错误：errors 的键是配置键，值是机器可读的规则码。 */
	@ExceptionHandler(InvalidSiteConfigValueException.class)
	public ResponseEntity<ProblemDetail> invalidSiteConfigValue(InvalidSiteConfigValueException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_SITE_CONFIG.problem();
		problem.setProperty("key", invalid.key().code());
		problem.setProperty("errors", Map.of(invalid.key().code(), invalid.problem().name()));
		return problem(problem);
	}

	@ExceptionHandler(InvalidSiteConfigRequestException.class)
	public ResponseEntity<ProblemDetail> invalidSiteConfigRequest(InvalidSiteConfigRequestException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_SITE_CONFIG.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return problem(problem);
	}

	@ExceptionHandler(SiteConfigConflictException.class)
	public ResponseEntity<ProblemDetail> siteConfigConflict(SiteConfigConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.CONFIG_VERSION_CONFLICT.problem();
		problem.setProperty("key", conflict.key().code());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return problem(problem);
	}

	@ExceptionHandler(SiteConfigAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> siteConfigAccessDenied() {
		return problem(ApiErrorCode.FORBIDDEN);
	}

	@ExceptionHandler(UnknownSiteConfigKeyException.class)
	public ResponseEntity<ProblemDetail> unknownSiteConfigKey() {
		return problem(ApiErrorCode.UNKNOWN_CONFIG_KEY);
	}

	private static ResponseEntity<ProblemDetail> problem(ApiErrorCode code) {
		return problem(code.problem());
	}

	private static ResponseEntity<ProblemDetail> problem(ProblemDetail problem) {
		return ResponseEntity.status(problem.getStatus())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(problem);
	}
}
