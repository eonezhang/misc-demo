package cn.tripcrm.cms.server.interfaces.rest.column;

import cn.tripcrm.cms.server.application.column.ColumnConflictException;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.domain.column.ColumnDomainException;
import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 栏目树与导航的错误体处理（支持 Java 25 模式匹配分发）。 */
@RestControllerAdvice
public class ColumnProblemAdvice {

	/** 领域异常统一模式匹配映射。 */
	@ExceptionHandler(ColumnDomainException.class)
	public ResponseEntity<ProblemDetail> handleColumnDomainException(ColumnDomainException ex) {
		return switch (ex) {
			case ColumnDomainException.InvalidData invalid ->
					fieldProblem(invalid.field(), invalid.reason());
			case ColumnDomainException.NotFound ignored ->
					ProblemResponses.of(ApiErrorCode.COLUMN_NOT_FOUND);
			case ColumnDomainException.CodeAlreadyExists ignored ->
					ProblemResponses.of(ApiErrorCode.COLUMN_CODE_CONFLICT);
			case ColumnDomainException.HasChildren ignored ->
					ProblemResponses.of(ApiErrorCode.COLUMN_HAS_CHILDREN);
			case ColumnDomainException.HasArticles ignored ->
					ProblemResponses.of(ApiErrorCode.COLUMN_HAS_ARTICLES);
			case ColumnDomainException.TreeTooDeep deep -> {
				ProblemDetail problem = ApiErrorCode.COLUMN_TREE_TOO_DEEP.problem();
				problem.setProperty("maxDepth", deep.maxDepth());
				yield ProblemResponses.of(problem);
			}
			case ColumnDomainException.VersionConflict ignored ->
					ProblemResponses.of(ApiErrorCode.COLUMN_VERSION_CONFLICT);
		};
	}

	@ExceptionHandler(InvalidColumnRequestException.class)
	public ResponseEntity<ProblemDetail> invalidColumnRequest(InvalidColumnRequestException invalid) {
		return fieldProblem(invalid.field(), invalid.code());
	}

	@ExceptionHandler(ColumnConflictException.class)
	public ResponseEntity<ProblemDetail> columnVersionConflict(ColumnConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.COLUMN_VERSION_CONFLICT.problem();
		problem.setProperty("columnId", conflict.columnId());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	private ResponseEntity<ProblemDetail> fieldProblem(String field, String reason) {
		ProblemDetail problem = ApiErrorCode.INVALID_COLUMN_REQUEST.problem();
		problem.setProperty("errors", Map.of(field, reason));
		return ProblemResponses.of(problem);
	}
}
