package cn.tripcrm.cms.server.tag.interfaces;

import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import cn.tripcrm.cms.server.tag.application.TagConflictException;
import cn.tripcrm.cms.server.tag.domain.TagDomainException;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 标签词表的错误体处理（支持 Java 25 模式匹配分发）。 */
@RestControllerAdvice
public class TagProblemAdvice {

	/** 领域异常统一模式匹配映射。 */
	@ExceptionHandler(TagDomainException.class)
	public ResponseEntity<ProblemDetail> handleTagDomainException(TagDomainException ex) {
		return switch (ex) {
			case TagDomainException.InvalidData invalid ->
					ProblemResponses.fieldError(ApiErrorCode.INVALID_TAG_REQUEST, invalid.field(), invalid.reason());
			case TagDomainException.NotFound _ ->
					ProblemResponses.of(ApiErrorCode.TAG_NOT_FOUND);
			case TagDomainException.NormalizedNameConflict _ ->
					ProblemResponses.of(ApiErrorCode.TAG_NAME_CONFLICT);
			case TagDomainException.HasReferences _ ->
					ProblemResponses.of(ApiErrorCode.TAG_HAS_REFERENCES);
			case TagDomainException.Deactivated _ ->
					ProblemResponses.of(ApiErrorCode.TAG_DEACTIVATED);
			case TagDomainException.VersionConflict _ ->
					ProblemResponses.of(ApiErrorCode.TAG_VERSION_CONFLICT);
		};
	}

	@ExceptionHandler(InvalidTagRequestException.class)
	public ResponseEntity<ProblemDetail> invalidTagRequest(InvalidTagRequestException invalid) {
		return ProblemResponses.fieldError(ApiErrorCode.INVALID_TAG_REQUEST, invalid.field(), invalid.code());
	}

	@ExceptionHandler(TagConflictException.class)
	public ResponseEntity<ProblemDetail> tagVersionConflict(TagConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.TAG_VERSION_CONFLICT.problem();
		problem.setProperty("tagId", conflict.tagId());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}
}
