package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.ArticleReviewService;
import cn.tripcrm.cms.server.article.application.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.ArticleSubmissionService;
import cn.tripcrm.cms.server.article.application.ReviewQueueQuery;
import cn.tripcrm.cms.server.article.application.ReviewQueueView;
import cn.tripcrm.cms.server.article.application.ReviewRecordQuery;
import cn.tripcrm.cms.server.article.domain.ReviewQueueCriteria;
import cn.tripcrm.cms.server.article.domain.ReviewQueueSort;
import cn.tripcrm.cms.server.article.domain.ReviewState;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.ReviewDecisionRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.ReviewRecordResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.SubmitArticleRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.WithdrawSubmissionRequest;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "后台-文章审校", description = "文章提审、撤回提交、审核决定与审核队列")
@SecurityRequirement(name = "SessionAuth")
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

	@Operation(summary = "提交文章审核", description = "作者将草稿提交进入审核流程（状态变迁为 IN_REVIEW）。需要 expectedVersion 乐观锁版本号。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/submission")
	public ArticleResponse submit(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@RequestBody SubmitArticleRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		ArticleSnapshot snapshot = submissions.submit(siteCode, actorId(authentication), articleId,
				request.expectedVersion(), request.note());
		return ArticleResponse.of(snapshot);
	}

	@Operation(summary = "撤回提审", description = "作者撤回已提交的审核请求，文章退回草稿状态。需要 expectedVersion。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/submission/withdrawal")
	public ArticleResponse withdraw(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@RequestBody WithdrawSubmissionRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		ArticleSnapshot snapshot = submissions.withdrawSubmission(siteCode, actorId(authentication),
				articleId, request.expectedVersion());
		return ArticleResponse.of(snapshot);
	}

	/** 认可或打回：decision 是 APPROVE / REJECT；打回理由由领域强制必填。 */
	@Operation(summary = "审核裁决（通过或打回）", description = "对处于审核中的文章进行裁决。decision 取值为 APPROVE 或 REJECT。通过时可附带 publishAt（预约发布时间）；打回时 reason 必填。需要本站 article:review 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/reviews")
	public ArticleResponse review(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@RequestBody ReviewDecisionRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		String decision = request.decision() == null ? "" : request.decision().strip().toUpperCase(Locale.ROOT);
		ArticleSnapshot snapshot = switch (decision) {
			case "APPROVE" -> reviews.approve(siteCode, actorId(authentication), articleId,
					request.expectedVersion(), parsePublishAt(request.publishAt()));
			case "REJECT" -> {
				rejectPublishAtOnRejection(request);
				yield reviews.reject(siteCode, actorId(authentication), articleId,
						request.expectedVersion(), request.reason());
			}
			default -> throw new InvalidArticleReviewRequestException("decision", "UNKNOWN_DECISION");
		};
		return ArticleResponse.of(snapshot);
	}

	private static void rejectPublishAtOnRejection(ReviewDecisionRequest request) {
		if (request.publishAt() != null && !request.publishAt().isBlank()) {
			throw new InvalidArticleReviewRequestException("publishAt", "PUBLISH_AT_NOT_ALLOWED");
		}
	}

	/** 审核留痕：只读、只增不改；没有更新与删除接口。 */
	@Operation(summary = "查询文章审核留痕记录", description = "只读查询指定文章的历史审核留痕（审核人、时间、结论、理由及提交说明）。按时间升序排列。")
	@GetMapping("/api/admin/sites/{siteCode}/articles/{articleId}/reviews")
	public List<ReviewRecordResponse> reviewRecords(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Parameter(hidden = true) Authentication authentication) {
		return reviewRecords.list(siteCode, actorId(authentication), articleId).stream()
				.map(ReviewRecordResponse::of)
				.toList();
	}

	/** 审核队列：默认待审、按提交时间倒序；排序字段只接受白名单。 */
	@Operation(summary = "分页查询审核队列", description = "分页检索站点的审核任务队列。支持按状态（IN_REVIEW / APPROVED / REJECTED）筛选与指定字段排序。需要本站成员且持有相应审核权限。")
	@GetMapping("/api/admin/sites/{siteCode}/review-queue")
	public PageResponse<ArticleResponse> queue(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "审核状态（IN_REVIEW、APPROVED、REJECTED）", example = "IN_REVIEW")
			@RequestParam(defaultValue = "IN_REVIEW") String status,
			@Parameter(description = "排序字段（支持 -submittedAt、-updatedAt 等）", example = "-submittedAt")
			@RequestParam(defaultValue = DEFAULT_QUEUE_SORT) String sort,
			@Parameter(description = "页码（从 0 开始）", example = "0")
			@RequestParam(defaultValue = "0") int page,
			@Parameter(description = "每页大小（1-100）", example = "20")
			@RequestParam(defaultValue = "20") int size,
			@Parameter(hidden = true) Authentication authentication) {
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
