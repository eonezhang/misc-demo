package cn.tripcrm.cms.server.interfaces.rest.tag;

import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.tag.TagAccessDeniedException;
import cn.tripcrm.cms.server.application.tag.TagConflictException;
import cn.tripcrm.cms.server.domain.tag.InvalidTagDataException;
import cn.tripcrm.cms.server.domain.tag.TagDeactivatedException;
import cn.tripcrm.cms.server.domain.tag.TagHasReferencesException;
import cn.tripcrm.cms.server.domain.tag.TagNormalizedNameConflictException;
import cn.tripcrm.cms.server.domain.tag.TagNotFoundException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 标签词表的错误体；站点解析、登录与权限的通用 advice 独立存在。 */
@RestControllerAdvice
public class TagProblemAdvice {

	/** 字段级错误：errors 的键是字段名，值是机器可读的规则码。 */
	@ExceptionHandler(InvalidTagDataException.class)
	public ResponseEntity<ProblemDetail> invalidTagData(InvalidTagDataException invalid) {
		return fieldProblem(invalid.field(), invalid.reason());
	}

	@ExceptionHandler(InvalidTagRequestException.class)
	public ResponseEntity<ProblemDetail> invalidTagRequest(InvalidTagRequestException invalid) {
		return fieldProblem(invalid.field(), invalid.code());
	}

	private ResponseEntity<ProblemDetail> fieldProblem(String field, String reason) {
		ProblemDetail problem = ApiErrorCode.INVALID_TAG_REQUEST.problem();
		problem.setProperty("errors", Map.of(field, reason));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(TagNotFoundException.class)
	public ResponseEntity<ProblemDetail> tagNotFound() {
		return ProblemResponses.of(ApiErrorCode.TAG_NOT_FOUND);
	}

	@ExceptionHandler(TagNormalizedNameConflictException.class)
	public ResponseEntity<ProblemDetail> tagNameConflict() {
		return ProblemResponses.of(ApiErrorCode.TAG_NAME_CONFLICT);
	}

	@ExceptionHandler(TagConflictException.class)
	public ResponseEntity<ProblemDetail> tagVersionConflict(TagConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.TAG_VERSION_CONFLICT.problem();
		problem.setProperty("tagId", conflict.tagId());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(TagHasReferencesException.class)
	public ResponseEntity<ProblemDetail> tagHasReferences() {
		return ProblemResponses.of(ApiErrorCode.TAG_HAS_REFERENCES);
	}

	@ExceptionHandler(TagDeactivatedException.class)
	public ResponseEntity<ProblemDetail> tagDeactivated() {
		return ProblemResponses.of(ApiErrorCode.TAG_DEACTIVATED);
	}

	@ExceptionHandler(TagAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> tagAccessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}
}
