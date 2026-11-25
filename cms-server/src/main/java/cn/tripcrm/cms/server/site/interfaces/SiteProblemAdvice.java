package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponses;
import cn.tripcrm.cms.server.site.application.SiteConfigConflictException;
import cn.tripcrm.cms.server.site.domain.SiteDomainException;
import cn.tripcrm.cms.server.site.domain.SiteNotFoundException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 站点与站点配置端点的专属错误体。 */
@RestControllerAdvice
public class SiteProblemAdvice {

	@ExceptionHandler(SiteDomainException.class)
	public ResponseEntity<ProblemDetail> handleSiteDomain(SiteDomainException ex) {
		return switch (ex) {
			case SiteDomainException.InvalidData _ -> ProblemResponses.of(ApiErrorCode.INVALID_SITE_REQUEST);
			case SiteDomainException.AlreadyExists _ -> ProblemResponses.of(ApiErrorCode.SITE_CODE_CONFLICT);
			case SiteDomainException.InvalidConfigValue invalid -> {
				ProblemDetail problem = ApiErrorCode.INVALID_SITE_CONFIG.problem();
				problem.setProperty("key", invalid.key().code());
				problem.setProperty("errors", Map.of(invalid.key().code(), invalid.problem().name()));
				yield ProblemResponses.of(problem);
			}
			case SiteDomainException.ConfigVersionConflict conflict -> {
				ProblemDetail problem = ApiErrorCode.CONFIG_VERSION_CONFLICT.problem();
				problem.setProperty("key", conflict.key().code());
				problem.setProperty("currentVersion", conflict.currentVersion());
				problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
				yield ProblemResponses.of(problem);
			}
		};
	}

	@ExceptionHandler(InvalidSiteToggleException.class)
	public ResponseEntity<ProblemDetail> invalidSiteToggle() {
		return ProblemResponses.of(ApiErrorCode.INVALID_SITE_TOGGLE);
	}

	@ExceptionHandler(SiteNotFoundException.class)
	public ResponseEntity<ProblemDetail> siteNotFound() {
		return ProblemResponses.of(ApiErrorCode.SITE_NOT_FOUND);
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

	@ExceptionHandler(UnknownSiteConfigKeyException.class)
	public ResponseEntity<ProblemDetail> unknownSiteConfigKey() {
		return ProblemResponses.of(ApiErrorCode.UNKNOWN_CONFIG_KEY);
	}
}
