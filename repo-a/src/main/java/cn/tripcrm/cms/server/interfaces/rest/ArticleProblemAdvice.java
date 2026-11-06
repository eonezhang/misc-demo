package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.article.ArticleAccessDeniedException;
import cn.tripcrm.cms.server.application.article.ArticleConflictException;
import cn.tripcrm.cms.server.application.article.TagLimitExceededException;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.domain.article.ArticleNotFoundException;
import cn.tripcrm.cms.server.domain.article.ArticleNotEditableException;
import cn.tripcrm.cms.server.domain.article.ArticleSlugConflictException;
import cn.tripcrm.cms.server.domain.article.InvalidArticleDataException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 文章写路径的错误体；站点解析、登录与权限的通用 advice 独立存在。 */
@RestControllerAdvice
public class ArticleProblemAdvice {

	/** 字段级错误：errors 的键是字段名，值是机器可读的规则码。 */
	@ExceptionHandler(InvalidArticleDataException.class)
	public ResponseEntity<ProblemDetail> invalidArticleData(InvalidArticleDataException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_ARTICLE_REQUEST.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.reason()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleNotFoundException.class)
	public ResponseEntity<ProblemDetail> articleNotFound() {
		return ProblemResponses.of(ApiErrorCode.ARTICLE_NOT_FOUND);
	}

	@ExceptionHandler(ArticleSlugConflictException.class)
	public ResponseEntity<ProblemDetail> slugConflict(ArticleSlugConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_SLUG_CONFLICT.problem();
		problem.setProperty("slug", conflict.slug());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleConflictException.class)
	public ResponseEntity<ProblemDetail> versionConflict(ArticleConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_VERSION_CONFLICT.problem();
		problem.setProperty("articleId", conflict.articleId());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleNotEditableException.class)
	public ResponseEntity<ProblemDetail> notEditable(ArticleNotEditableException notEditable) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_NOT_EDITABLE.problem();
		problem.setProperty("reviewState", notEditable.reviewState().name());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(TagLimitExceededException.class)
	public ResponseEntity<ProblemDetail> tagLimitExceeded(TagLimitExceededException exceeded) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_TAG_LIMIT_EXCEEDED.problem();
		problem.setDetail("A site allows at most " + exceeded.limit()
				+ " tags per article; this request has " + exceeded.actual() + ".");
		problem.setProperty("limit", exceeded.limit());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> accessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}
}
