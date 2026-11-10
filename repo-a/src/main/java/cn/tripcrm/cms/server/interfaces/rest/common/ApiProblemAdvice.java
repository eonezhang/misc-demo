package cn.tripcrm.cms.server.interfaces.rest.common;

import cn.tripcrm.cms.server.interfaces.rest.site.InvalidSiteConfigRequestException;
import cn.tripcrm.cms.server.interfaces.rest.site.InvalidSiteToggleException;
import cn.tripcrm.cms.server.interfaces.rest.site.UnknownSiteConfigKeyException;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.security.LoginLockedException;
import cn.tripcrm.cms.server.application.site.SiteConfigAccessDeniedException;
import cn.tripcrm.cms.server.application.site.SiteConfigConflictException;
import cn.tripcrm.cms.server.domain.site.InvalidSiteConfigValueException;
import cn.tripcrm.cms.server.domain.site.InvalidSiteDataException;
import cn.tripcrm.cms.server.domain.site.SiteAlreadyExistsException;
import cn.tripcrm.cms.server.domain.site.SiteNotFoundException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 登录、站点与站点配置的错误体；账号/角色/成员各自的 advice 独立存在。 */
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

	@ExceptionHandler(InvalidSiteDataException.class)
	public ResponseEntity<ProblemDetail> invalidSite() {
		return ProblemResponses.of(ApiErrorCode.INVALID_SITE_REQUEST);
	}

	@ExceptionHandler(InvalidSiteToggleException.class)
	public ResponseEntity<ProblemDetail> invalidSiteToggle() {
		return ProblemResponses.of(ApiErrorCode.INVALID_SITE_TOGGLE);
	}

	@ExceptionHandler(SiteAlreadyExistsException.class)
	public ResponseEntity<ProblemDetail> siteAlreadyExists() {
		return ProblemResponses.of(ApiErrorCode.SITE_CODE_CONFLICT);
	}

	@ExceptionHandler(SiteNotFoundException.class)
	public ResponseEntity<ProblemDetail> siteNotFound() {
		return ProblemResponses.of(ApiErrorCode.SITE_NOT_FOUND);
	}

	/** 字段级错误：errors 的键是配置键，值是机器可读的规则码。 */
	@ExceptionHandler(InvalidSiteConfigValueException.class)
	public ResponseEntity<ProblemDetail> invalidSiteConfigValue(InvalidSiteConfigValueException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_SITE_CONFIG.problem();
		problem.setProperty("key", invalid.key().code());
		problem.setProperty("errors", Map.of(invalid.key().code(), invalid.problem().name()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(InvalidSiteConfigRequestException.class)
	public ResponseEntity<ProblemDetail> invalidSiteConfigRequest(InvalidSiteConfigRequestException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_SITE_CONFIG.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(SiteConfigConflictException.class)
	public ResponseEntity<ProblemDetail> siteConfigConflict(SiteConfigConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.CONFIG_VERSION_CONFLICT.problem();
		problem.setProperty("key", conflict.key().code());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(SiteConfigAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> siteConfigAccessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}

	@ExceptionHandler(UnknownSiteConfigKeyException.class)
	public ResponseEntity<ProblemDetail> unknownSiteConfigKey() {
		return ProblemResponses.of(ApiErrorCode.UNKNOWN_CONFIG_KEY);
	}
}
