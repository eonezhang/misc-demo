package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.write.ArticleReviewService;
import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.write.ArticleSubmissionService;
import cn.tripcrm.cms.server.article.application.query.ReviewQueueQuery;
import cn.tripcrm.cms.server.article.application.dto.ReviewQueueView;
import cn.tripcrm.cms.server.article.application.query.ReviewRecordQuery;
import cn.tripcrm.cms.server.article.interfaces.dto.ArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.ReviewDecisionRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.ReviewQueueQueryParams;
import cn.tripcrm.cms.server.article.interfaces.dto.ReviewRecordResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.SubmitArticleRequest;
import cn.tripcrm.cms.server.article.interfaces.dto.WithdrawSubmissionRequest;
import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 审核流程的后台端点：提审、撤回提交、审核队列与只增不改的审核留痕。权限与作者归属由应用层裁定，
 * 不是本站成员统一 404；URL 不承载任何授权判断。
 */
@Tag(name = "后台-文章审校", description = "文章提审、撤回提交、审核决定与审核队列")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_ARTICLE_REVIEW_REQUEST")
@RestController
public class AdminArticleReviewController {

	private final ArticleSubmissionService submissions;
	private final ArticleReviewService reviews;
	private final ReviewQueueQuery queue;
	private final ReviewRecordQuery reviewRecords;
	private final CurrentStaffAccount currentStaffAccount;
	private final ArticleWebMapper mapper;

	public AdminArticleReviewController(ArticleSubmissionService submissions, ArticleReviewService reviews,
			ReviewQueueQuery queue, ReviewRecordQuery reviewRecords, CurrentStaffAccount currentStaffAccount,
			ArticleWebMapper mapper) {
		this.submissions = submissions;
		this.reviews = reviews;
		this.queue = queue;
		this.reviewRecords = reviewRecords;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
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
			@Valid @RequestBody SubmitArticleRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		ArticleSnapshot snapshot = submissions.submit(siteCode, actorId(authentication), articleId,
				request.expectedVersion(), request.note());
		return mapper.toArticleResponse(snapshot);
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
			@Valid @RequestBody WithdrawSubmissionRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		ArticleSnapshot snapshot = submissions.withdrawSubmission(siteCode, actorId(authentication),
				articleId, request.expectedVersion());
		return mapper.toArticleResponse(snapshot);
	}

	/** 认可或打回：decision 是 APPROVE / REJECT；打回理由由请求校验与领域共同强制必填。 */
	@Operation(summary = "审核裁决（通过或打回）", description = "对处于审核中的文章进行裁决。decision 取值为 APPROVE 或 REJECT。通过时可附带 publishAt（预约发布时间）；打回时 reason 必填。需要本站 article:review 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/reviews")
	public ArticleResponse review(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章 ID", example = "1001")
			@PathVariable long articleId,
			@Valid @RequestBody ReviewDecisionRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toArticleResponse(reviews.decide(siteCode, actorId(authentication), articleId,
				request.expectedVersion(), request.toDecision()));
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
				.map(mapper::toReviewRecordResponse)
				.toList();
	}

	/** 审核队列：默认待审、按提交时间倒序；排序字段只接受白名单。 */
	@Operation(summary = "分页查询审核队列", description = "分页检索站点的审核任务队列。支持按状态（IN_REVIEW / APPROVED / REJECTED）筛选与指定字段排序。需要本站成员且持有相应审核权限。")
	@InvalidRequestCode("INVALID_REVIEW_QUEUE_QUERY")
	@GetMapping("/api/admin/sites/{siteCode}/review-queue")
	public PageResponse<ArticleResponse> queue(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@ParameterObject @Valid ReviewQueueQueryParams params,
			@Parameter(hidden = true) Authentication authentication) {
		ReviewQueueView result = queue.list(siteCode, actorId(authentication),
				params.toCriteria(), params.page(), params.size());
		List<ArticleResponse> items = result.items().stream().map(mapper::toArticleResponse).toList();
		return PageResponse.of(items, result.total(), params.page(), params.size());
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
