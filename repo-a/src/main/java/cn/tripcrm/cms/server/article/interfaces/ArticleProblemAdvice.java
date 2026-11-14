package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.ArticleConflictException;
import cn.tripcrm.cms.server.article.application.ArticleDiffNotAvailableException;
import cn.tripcrm.cms.server.article.application.ArticleSubmissionRejectedException;
import cn.tripcrm.cms.server.article.application.InvalidPublicArticleQueryException;
import cn.tripcrm.cms.server.article.application.SubmissionProblem;
import cn.tripcrm.cms.server.article.application.TagLimitExceededException;
import cn.tripcrm.cms.server.common.error.ApiErrorCode;
import cn.tripcrm.cms.server.article.domain.ArticleDomainException;
import cn.tripcrm.cms.server.common.interfaces.ProblemResponses;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** 文章写路径的错误体；站点解析、登录与权限的通用 advice 独立存在。 */
@RestControllerAdvice
public class ArticleProblemAdvice {

	@ExceptionHandler(ArticleDomainException.class)
	public ResponseEntity<ProblemDetail> handleArticleDomain(ArticleDomainException ex) {
		return switch (ex) {
			case ArticleDomainException.InvalidData invalid -> {
				ProblemDetail problem = ApiErrorCode.INVALID_ARTICLE_REQUEST.problem();
				problem.setProperty("errors", Map.of(invalid.field(), invalid.reason()));
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.NotFound _ ->
					ProblemResponses.of(ApiErrorCode.ARTICLE_NOT_FOUND);
			case ArticleDomainException.SlugConflict conflict -> {
				ProblemDetail problem = ApiErrorCode.ARTICLE_SLUG_CONFLICT.problem();
				problem.setProperty("slug", conflict.slug());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.SlugImmutable _ -> {
				ProblemDetail problem = ApiErrorCode.PUBLISHED_ARTICLE_SLUG_IMMUTABLE.problem();
				problem.setProperty("errors", Map.of("slug", "PUBLISHED_ARTICLE_SLUG_IMMUTABLE"));
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.VersionConflict conflict -> {
				ProblemDetail problem = ApiErrorCode.ARTICLE_VERSION_CONFLICT.problem();
				problem.setProperty("currentVersion", conflict.currentVersion());
				problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.NotEditable notEditable -> {
				ProblemDetail problem = ApiErrorCode.ARTICLE_NOT_EDITABLE.problem();
				problem.setProperty("reviewState", notEditable.reviewState().name());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.ReviewTransitionNotAllowed notAllowed -> {
				ProblemDetail problem = ApiErrorCode.ARTICLE_REVIEW_STATE_CONFLICT.problem();
				problem.setProperty("action", notAllowed.action());
				problem.setProperty("reviewState", notAllowed.reviewState().name());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.PublicationTransitionNotAllowed notAllowed -> {
				ProblemDetail problem = ApiErrorCode.ARTICLE_PUBLICATION_STATE_CONFLICT.problem();
				problem.setProperty("action", notAllowed.action());
				problem.setProperty("publicationState", notAllowed.publicationState().name());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.DeletionNotAllowed notAllowed -> {
				ProblemDetail problem = ApiErrorCode.ARTICLE_DELETE_REQUIRES_WITHDRAWAL.problem();
				problem.setProperty("articleId", notAllowed.articleId());
				problem.setProperty("publicationState", notAllowed.publicationState().name());
				problem.setProperty("reviewState", notAllowed.reviewState().name());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.ScheduledPublicationOutOfWindow outOfWindow -> {
				ProblemDetail problem = ApiErrorCode.SCHEDULED_PUBLICATION_OUT_OF_WINDOW.problem();
				problem.setDetail("The scheduled publication time must be between "
						+ outOfWindow.earliest() + " and " + outOfWindow.latest() + ".");
				problem.setProperty("earliest", outOfWindow.earliest());
				problem.setProperty("latest", outOfWindow.latest());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.ScheduledPublicationNotPending notPending -> {
				ProblemDetail problem = ApiErrorCode.ARTICLE_SCHEDULE_CONFLICT.problem();
				problem.setProperty("reviewState", notPending.reviewState().name());
				problem.setProperty("scheduled", notPending.scheduled());
				yield ProblemResponses.of(problem);
			}
			case ArticleDomainException.SelfReviewForbidden _ ->
					ProblemResponses.of(ApiErrorCode.SELF_REVIEW_FORBIDDEN);
		};
	}

	@ExceptionHandler(ArticleConflictException.class)
	public ResponseEntity<ProblemDetail> versionConflict(ArticleConflictException conflict) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_VERSION_CONFLICT.problem();
		problem.setProperty("articleId", conflict.articleId());
		problem.setProperty("currentVersion", conflict.currentVersion());
		problem.setProperty("lastModifiedBy", conflict.lastModifiedBy());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(ArticleDiffNotAvailableException.class)
	public ResponseEntity<ProblemDetail> diffNotAvailable(ArticleDiffNotAvailableException unavailable) {
		return ProblemResponses.of(ApiErrorCode.ARTICLE_DIFF_NOT_AVAILABLE);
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

	@ExceptionHandler(TagLimitExceededException.class)
	public ResponseEntity<ProblemDetail> tagLimitExceeded(TagLimitExceededException exceeded) {
		ProblemDetail problem = ApiErrorCode.ARTICLE_TAG_LIMIT_EXCEEDED.problem();
		problem.setDetail("A site allows at most " + exceeded.limit()
				+ " tags per article; this request has " + exceeded.actual() + ".");
		problem.setProperty("limit", exceeded.limit());
		return ProblemResponses.of(problem);
	}

	@ExceptionHandler(InvalidPublicArticleQueryException.class)
	public ResponseEntity<ProblemDetail> invalidPublicQuery(InvalidPublicArticleQueryException invalid) {
		ProblemDetail problem = ApiErrorCode.INVALID_PUBLIC_QUERY.problem();
		problem.setProperty("errors", Map.of(invalid.field(), invalid.code()));
		return ProblemResponses.of(problem);
	}

	/** 提审被拒的一项原因；mediaId 与 limit 只在对应规则下出现。 */
	private record SubmissionProblemView(String field, String code, Long mediaId, Integer limit) {

		static SubmissionProblemView of(SubmissionProblem problem) {
			return new SubmissionProblemView(problem.field(), problem.code(), problem.mediaId(),
					problem.limit());
		}
	}
}
