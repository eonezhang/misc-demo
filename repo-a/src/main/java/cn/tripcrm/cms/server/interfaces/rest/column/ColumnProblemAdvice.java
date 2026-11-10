package cn.tripcrm.cms.server.interfaces.rest.column;

import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import cn.tripcrm.cms.server.application.column.ColumnAccessDeniedException;
import cn.tripcrm.cms.server.application.column.ColumnConflictException;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.domain.column.ColumnCodeAlreadyExistsException;
import cn.tripcrm.cms.server.domain.column.ColumnHasArticlesException;
import cn.tripcrm.cms.server.domain.column.ColumnHasChildrenException;
import cn.tripcrm.cms.server.domain.column.ColumnNotFoundException;
import cn.tripcrm.cms.server.domain.column.ColumnTreeDepthException;
import cn.tripcrm.cms.server.domain.column.InvalidColumnDataException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 栏目树与导航的错误体；站点解析、账号与角色各自的 advice 独立存在。 */
@RestControllerAdvice
public class ColumnProblemAdvice {

	/** 字段级错误：errors 的键是字段名，值是机器可读的规则码。 */
	@ExceptionHandler(InvalidColumnDataException.class)
	public ResponseEntity<ProblemDetail> invalidColumnData(InvalidColumnDataException invalid) {
		return fieldProblem(invalid.field(), invalid.reason());
	}

	@ExceptionHandler(InvalidColumnRequestException.class)
	public ResponseEntity<ProblemDetail> invalidColumnRequest(InvalidColumnRequestException invalid) {
		return fieldProblem(invalid.field(), invalid.code());
	}

	private ResponseEntity<ProblemDetail> fieldProblem(String field, String reason) {
		ProblemDetail problem = ApiErrorCode.INVALID_COLUMN_REQUEST.problem();
		problem.setProperty("errors", Map.of(field, reason));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ColumnTreeDepthException.class)
	public ResponseEntity<ProblemDetail> columnTreeTooDeep(ColumnTreeDepthException deep) {
		ProblemDetail problem = ApiErrorCode.COLUMN_TREE_TOO_DEEP.problem();
		problem.setProperty("maxDepth", deep.maxDepth());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ColumnCodeAlreadyExistsException.class)
	public ResponseEntity<ProblemDetail> columnCodeConflict(ColumnCodeAlreadyExistsException conflict) {
		return ProblemResponses.of(ApiErrorCode.COLUMN_CODE_CONFLICT);
	}

	@ExceptionHandler(ColumnNotFoundException.class)
	public ResponseEntity<ProblemDetail> columnNotFound() {
		return ProblemResponses.of(ApiErrorCode.COLUMN_NOT_FOUND);
	}

	@ExceptionHandler(ColumnConflictException.class)
	public ResponseEntity<ProblemDetail> columnVersionConflict(ColumnConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.COLUMN_VERSION_CONFLICT.problem();
		problem.setProperty("columnId", conflict.columnId());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ColumnHasChildrenException.class)
	public ResponseEntity<ProblemDetail> columnHasChildren() {
		return ProblemResponses.of(ApiErrorCode.COLUMN_HAS_CHILDREN);
	}

	@ExceptionHandler(ColumnHasArticlesException.class)
	public ResponseEntity<ProblemDetail> columnHasArticles() {
		return ProblemResponses.of(ApiErrorCode.COLUMN_HAS_ARTICLES);
	}

	@ExceptionHandler(ColumnAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> columnAccessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}
}
