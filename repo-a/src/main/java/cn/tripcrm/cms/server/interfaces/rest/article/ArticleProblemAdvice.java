package cn.tripcrm.cms.server.interfaces.rest.article;

import cn.tripcrm.cms.server.interfaces.rest.common.ProblemResponses;
import cn.tripcrm.cms.server.application.article.ArticleAccessDeniedException;
import cn.tripcrm.cms.server.application.article.ArticleConflictException;
import cn.tripcrm.cms.server.application.article.ArticleSubmissionRejectedException;
import cn.tripcrm.cms.server.application.article.InvalidPublicArticleQueryException;
import cn.tripcrm.cms.server.application.article.SubmissionProblem;
import cn.tripcrm.cms.server.application.article.TagLimitExceededException;
import cn.tripcrm.cms.server.application.error.ApiErrorCode;
import cn.tripcrm.cms.server.domain.article.ArticleDeletionNotAllowedException;
import cn.tripcrm.cms.server.domain.article.ArticleNotFoundException;
import cn.tripcrm.cms.server.domain.article.ArticleNotEditableException;
import cn.tripcrm.cms.server.domain.article.PublicationTransitionNotAllowedException;
import cn.tripcrm.cms.server.domain.article.ArticleSlugConflictException;
import cn.tripcrm.cms.server.domain.article.InvalidArticleDataException;
import cn.tripcrm.cms.server.domain.article.ReviewTransitionNotAllowedException;
import cn.tripcrm.cms.server.domain.article.ScheduledPublicationNotPendingException;
import cn.tripcrm.cms.server.domain.article.ScheduledPublicationOutOfWindowException;
import cn.tripcrm.cms.server.domain.article.SelfReviewForbiddenException;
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

	@ExceptionHandler(InvalidArticleReviewRequestException.class)
	public ResponseEntity<ProblemDetail> invalidReviewRequest(InvalidArticleReviewRequestException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_ARTICLE_REVIEW_REQUEST.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(InvalidReviewQueueQueryException.class)
	public ResponseEntity<ProblemDetail> invalidQueueQuery(InvalidReviewQueueQueryException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_REVIEW_QUEUE_QUERY.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleSubmissionRejectedException.class)
	public ResponseEntity<ProblemDetail> submissionRejected(ArticleSubmissionRejectedException rejected) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_SUBMISSION_REJECTED.problem();
		problem.setProperty("problems", rejected.problems().stream().map(SubmissionProblemView::of).toList());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ReviewTransitionNotAllowedException.class)
	public ResponseEntity<ProblemDetail> reviewTransitionNotAllowed(
			ReviewTransitionNotAllowedException notAllowed) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_REVIEW_STATE_CONFLICT.problem();
		problem.setProperty("action", notAllowed.action());
		problem.setProperty("reviewState", notAllowed.reviewState().name());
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

	@ExceptionHandler(PublicationTransitionNotAllowedException.class)
	public ResponseEntity<ProblemDetail> publicationTransitionNotAllowed(
			PublicationTransitionNotAllowedException notAllowed) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_PUBLICATION_STATE_CONFLICT.problem();
		problem.setProperty("action", notAllowed.action());
		problem.setProperty("publicationState", notAllowed.publicationState().name());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleDeletionNotAllowedException.class)
	public ResponseEntity<ProblemDetail> deletionNotAllowed(ArticleDeletionNotAllowedException notAllowed) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_DELETE_REQUIRES_WITHDRAWAL.problem();
		problem.setProperty("articleId", notAllowed.articleId());
		problem.setProperty("publicationState", notAllowed.publicationState().name());
		problem.setProperty("reviewState", notAllowed.reviewState().name());
		return ProblemResponses.of(problem);
	}

	/** 预约越界时把算出的合法区间一并返回，前端可以显示"最晚可排到何时"而不是只报一句失败。 */
	@ExceptionHandler(ScheduledPublicationOutOfWindowException.class)
	public ResponseEntity<ProblemDetail> scheduledPublicationOutOfWindow(
			ScheduledPublicationOutOfWindowException outOfWindow) {
		ProblemDetail problem = ApiErrorCode.SCHEDULED_PUBLICATION_OUT_OF_WINDOW.problem();
		problem.setDetail("The scheduled publication time must be between "
				+ outOfWindow.earliest() + " and " + outOfWindow.latest() + ".");
		problem.setProperty("earliest", outOfWindow.earliest());
		problem.setProperty("latest", outOfWindow.latest());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ScheduledPublicationNotPendingException.class)
	public ResponseEntity<ProblemDetail> scheduledPublicationNotPending(
			ScheduledPublicationNotPendingException notPending) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_SCHEDULE_CONFLICT.problem();
		problem.setProperty("reviewState", notPending.reviewState().name());
		problem.setProperty("scheduled", notPending.scheduled());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(InvalidPublicArticleQueryException.class)
	public ResponseEntity<ProblemDetail> invalidPublicQuery(InvalidPublicArticleQueryException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_PUBLIC_QUERY.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleAccessDeniedException.class)
	public ResponseEntity<ProblemDetail> accessDenied() {
		return ProblemResponses.of(ApiErrorCode.FORBIDDEN);
	}

	@ExceptionHandler(SelfReviewForbiddenException.class)
	public ResponseEntity<ProblemDetail> selfReviewForbidden() {
		return ProblemResponses.of(ApiErrorCode.SELF_REVIEW_FORBIDDEN);
	}

	/** 提审被拒的一项原因；mediaId 与 limit 只在对应规则下出现。 */
	private record SubmissionProblemView(String field, String code, Long mediaId, Integer limit) {

		static SubmissionProblemView of(SubmissionProblem problem) {
			return new SubmissionProblemView(problem.field(), problem.code(), problem.mediaId(),
					problem.limit());
		}
	}
}
