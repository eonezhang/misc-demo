package cn.tripcrm.cms.server.interfaces.rest.tag;

import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.application.tag.TagConflictException;
import cn.tripcrm.cms.server.domain.tag.TagDomainException;
import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 标签词表的错误体处理（支持 Java 25 模式匹配分发）。 */
@RestControllerAdvice
public class TagProblemAdvice {

	/** 领域异常统一模式匹配映射。 */
	@ExceptionHandler(TagDomainException.class)
	public ResponseEntity<ProblemDetail> handleTagDomainException(TagDomainException ex) {
		return switch (ex) {
			case TagDomainException.InvalidData invalid ->
					fieldProblem(invalid.field(), invalid.reason());
			case TagDomainException.NotFound ignored ->
					ProblemResponses.of(ApiErrorCode.TAG_NOT_FOUND);
			case TagDomainException.NormalizedNameConflict ignored ->
					ProblemResponses.of(ApiErrorCode.TAG_NAME_CONFLICT);
			case TagDomainException.HasReferences ignored ->
					ProblemResponses.of(ApiErrorCode.TAG_HAS_REFERENCES);
			case TagDomainException.Deactivated ignored ->
					ProblemResponses.of(ApiErrorCode.TAG_DEACTIVATED);
			case TagDomainException.VersionConflict ignored ->
					ProblemResponses.of(ApiErrorCode.TAG_VERSION_CONFLICT);
		};
	}

	@ExceptionHandler(InvalidTagRequestException.class)
	public ResponseEntity<ProblemDetail> invalidTagRequest(InvalidTagRequestException invalid) {
		return fieldProblem(invalid.field(), invalid.code());
	}

	@ExceptionHandler(TagConflictException.class)
	public ResponseEntity<ProblemDetail> tagVersionConflict(TagConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.TAG_VERSION_CONFLICT.problem();
		problem.setProperty("tagId", conflict.tagId());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	private ResponseEntity<ProblemDetail> fieldProblem(String field, String reason) {
		ProblemDetail problem = ApiErrorCode.INVALID_TAG_REQUEST.problem();
		problem.setProperty("errors", Map.of(field, reason));
		return ProblemResponses.of(problem);
	}
}
