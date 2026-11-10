package cn.tripcrm.cms.server.interfaces.rest.article;

import cn.tripcrm.cms.server.application.article.ArticleReviewService;
import cn.tripcrm.cms.server.application.article.ArticleSnapshot;
import cn.tripcrm.cms.server.application.article.ArticleSubmissionService;
import cn.tripcrm.cms.server.application.article.ReviewQueueQuery;
import cn.tripcrm.cms.server.application.article.ReviewQueueView;
import cn.tripcrm.cms.server.application.article.ReviewRecordQuery;
import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.domain.article.ReviewQueueCriteria;
import cn.tripcrm.cms.server.domain.article.ReviewQueueSort;
import cn.tripcrm.cms.server.domain.article.ReviewState;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.ArticleResponse;
import cn.tripcrm.cms.server.interfaces.rest.common.dto.PageResponse;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.ReviewDecisionRequest;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.ReviewRecordResponse;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.SubmitArticleRequest;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.WithdrawSubmissionRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

/**
 * 审核流程的后台端点：提审、撤回提交、审核队列与只增不改的审核留痕。权限与作者归属由应用层裁定，
 * 不是本站成员统一 404；URL 不承载任何授权判断。
 */
@RestController
public class AdminArticleReviewController {

	private static final String DEFAULT_QUEUE_SORT = "-submittedAt";
	private static final int MAX_PAGE_SIZE = 100;

	private final ArticleSubmissionService submissions;
	private final ArticleReviewService reviews;
	private final ReviewQueueQuery queue;
	private final ReviewRecordQuery reviewRecords;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminArticleReviewController(ArticleSubmissionService submissions, ArticleReviewService reviews,
			ReviewQueueQuery queue, ReviewRecordQuery reviewRecords, CurrentStaffAccount currentStaffAccount) {
		this.submissions = submissions;
		this.reviews = reviews;
		this.queue = queue;
		this.reviewRecords = reviewRecords;
		this.currentStaffAccount = currentStaffAccount;
	}

	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/submission")
	public ArticleResponse submit(@PathVariable String siteCode, @PathVariable long articleId,
			@RequestBody SubmitArticleRequest request, Authentication authentication) {
		ArticleSnapshot snapshot = submissions.submit(siteCode, actorId(authentication), articleId,
				request.expectedVersion(), request.note());
		return ArticleResponse.of(snapshot);
	}

	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/submission/withdrawal")
	public ArticleResponse withdraw(@PathVariable String siteCode, @PathVariable long articleId,
			@RequestBody WithdrawSubmissionRequest request, Authentication authentication) {
		ArticleSnapshot snapshot = submissions.withdrawSubmission(siteCode, actorId(authentication),
				articleId, request.expectedVersion());
		return ArticleResponse.of(snapshot);
	}

	/** 认可或打回：decision 是 APPROVE / REJECT；打回理由由领域强制必填。 */
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/reviews")
	public ArticleResponse review(@PathVariable String siteCode, @PathVariable long articleId,
			@RequestBody ReviewDecisionRequest request, Authentication authentication) {
		String decision = request.decision() == null ? "" : request.decision().strip().toUpperCase(Locale.ROOT);
		ArticleSnapshot snapshot = switch (decision) {
			case "APPROVE" -> reviews.approve(siteCode, actorId(authentication), articleId,
					request.expectedVersion(), parsePublishAt(request.publishAt()));
			case "REJECT" -> {
				if (request.publishAt() != null && !request.publishAt().isBlank()) {
					throw new InvalidArticleReviewRequestException("publishAt", "PUBLISH_AT_NOT_ALLOWED");
				}
				yield reviews.reject(siteCode, actorId(authentication), articleId,
						request.expectedVersion(), request.reason());
			}
			default -> throw new InvalidArticleReviewRequestException("decision", "UNKNOWN_DECISION");
		};
		return ArticleResponse.of(snapshot);
	}

	/** 审核留痕：只读、只增不改；没有更新与删除接口。 */
	@GetMapping("/api/admin/sites/{siteCode}/articles/{articleId}/reviews")
	public List<ReviewRecordResponse> reviewRecords(@PathVariable String siteCode,
			@PathVariable long articleId, Authentication authentication) {
		return reviewRecords.list(siteCode, actorId(authentication), articleId).stream()
				.map(ReviewRecordResponse::of)
				.toList();
	}

	/** 审核队列：默认待审、按提交时间倒序；排序字段只接受白名单。 */
	@GetMapping("/api/admin/sites/{siteCode}/review-queue")
	public PageResponse<ArticleResponse> queue(@PathVariable String siteCode,
			@RequestParam(defaultValue = "IN_REVIEW") String status,
			@RequestParam(defaultValue = DEFAULT_QUEUE_SORT) String sort,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			Authentication authentication) {
		if (page < 0) {
			throw new InvalidReviewQueueQueryException("page", "PAGE_OUT_OF_RANGE");
		}
		if (size < 1 || size > MAX_PAGE_SIZE) {
			throw new InvalidReviewQueueQueryException("size", "SIZE_OUT_OF_RANGE");
		}
		ReviewQueueView result = queue.list(siteCode, actorId(authentication),
				criteriaOf(status, sort), page, size);
		List<ArticleResponse> items = result.items().stream().map(ArticleResponse::of).toList();
		return PageResponse.of(items, result.total(), page, size);
	}

	private ReviewQueueCriteria criteriaOf(String status, String sort) {
		return new ReviewQueueCriteria(parseStatus(status), parseSort(sort), !sort.startsWith("-"));
	}

	private ReviewState parseStatus(String status) {
		try {
			return ReviewState.valueOf(status);
		} catch (IllegalArgumentException unknown) {
			throw new InvalidReviewQueueQueryException("status", "UNKNOWN_STATUS");
		}
	}

	private ReviewQueueSort parseSort(String sort) {
		String field = sort.startsWith("-") ? sort.substring(1) : sort;
		return ReviewQueueSort.byField(field)
				.orElseThrow(() -> new InvalidReviewQueueQueryException("sort", "UNKNOWN_SORT"));
	}

	/** 预约时间用带偏移的 ISO-8601 瞬时表达；存进领域后只有 UTC 瞬时，没有本地日期时间。 */
	private Instant parsePublishAt(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		try {
			return OffsetDateTime.parse(raw.strip()).toInstant();
		} catch (DateTimeException invalid) {
			throw new InvalidArticleReviewRequestException("publishAt", "PUBLISH_AT_INVALID_FORMAT");
		}
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
