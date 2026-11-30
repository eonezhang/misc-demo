package cn.tripcrm.cms.server.wechat.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.wechat.application.dto.WechatArticleStatusView;
import cn.tripcrm.cms.server.wechat.application.WechatDraftDeletionService;
import cn.tripcrm.cms.server.wechat.application.WechatDraftSyncService;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.WechatPreviewService;
import cn.tripcrm.cms.server.wechat.application.WechatPublicationService;
import cn.tripcrm.cms.server.wechat.application.WechatStatusService;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatArticleStatusResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatDraftSyncRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatJobResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatPreviewRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatPreviewResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatPublicationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** 文章维度的公众号动作：预览同步调用微信，提交类动作返回 202 与任务地址。 */
@Tag(name = "后台-公众号同步", description = "公众号内容预览、草稿同步、发布提交与状态")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_WECHAT_REQUEST")
@RestController
public class AdminWechatArticleController {

	private final WechatPreviewService previews;
	private final WechatDraftSyncService draftSyncs;
	private final WechatDraftDeletionService draftDeletions;
	private final WechatPublicationService publications;
	private final WechatStatusService statuses;
	private final CurrentStaffAccount currentStaffAccount;
	private final WechatWebMapper mapper;

	public AdminWechatArticleController(WechatPreviewService previews, WechatDraftSyncService draftSyncs,
			WechatDraftDeletionService draftDeletions, WechatPublicationService publications,
			WechatStatusService statuses, CurrentStaffAccount currentStaffAccount, WechatWebMapper mapper) {
		this.previews = previews;
		this.draftSyncs = draftSyncs;
		this.draftDeletions = draftDeletions;
		this.publications = publications;
		this.statuses = statuses;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "预览公众号内容", description = "在本地把正文适配为公众号 HTML，返回图片清单与阻断问题，不调用微信。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/wechat/previews")
	public WechatPreviewResponse preview(
			@PathVariable String siteCode,
			@PathVariable long articleId,
			@Valid @RequestBody WechatPreviewRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toResponse(previews.preview(siteCode, actorId(authentication), articleId,
				mapper.toCommand(request)));
	}

	@Operation(summary = "同步文章到公众号草稿箱", description = "创建草稿同步任务并返回 202；任务在后台执行，图片先上传微信图床。需要 wechat:sync 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/wechat/draft-syncs")
	public ResponseEntity<WechatJobResponse> syncDraft(
			@PathVariable String siteCode,
			@PathVariable long articleId,
			@Valid @RequestBody WechatDraftSyncRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		WechatJobView job = draftSyncs.start(siteCode, actorId(authentication), articleId,
				mapper.toCommand(request));
		return accepted(siteCode, job);
	}

	@Operation(summary = "删除公众号草稿", description = "仅删除未发布的远端草稿，已发布内容不支持撤回。返回 202 与任务地址。需要 wechat:sync 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@DeleteMapping("/api/admin/sites/{siteCode}/articles/{articleId}/wechat/draft")
	public ResponseEntity<WechatJobResponse> deleteDraft(
			@PathVariable String siteCode,
			@PathVariable long articleId,
			@RequestParam @NotNull @Min(0) Long expectedVersion,
			@Parameter(hidden = true) Authentication authentication) {
		WechatJobView job = draftDeletions.delete(siteCode, actorId(authentication), articleId, expectedVersion);
		return accepted(siteCode, job);
	}

	@Operation(summary = "提交公众号发布", description = "把已同步的草稿提交发布；发布不可撤销，confirmIrreversible 必须为 true。需要 wechat:publish 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/articles/{articleId}/wechat/publication-submissions")
	public ResponseEntity<WechatJobResponse> submitPublication(
			@PathVariable String siteCode,
			@PathVariable long articleId,
			@Valid @RequestBody WechatPublicationRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		WechatJobView job = publications.submit(siteCode, actorId(authentication), articleId,
				mapper.toCommand(request));
		return accepted(siteCode, job);
	}

	@Operation(summary = "读取文章公众号状态", description = "读取同步水位、远端身份、发布状态与能力位；不调用微信，只反映本地已确认的事实。需要文章读权限。")
	@GetMapping("/api/admin/sites/{siteCode}/articles/{articleId}/wechat/status")
	public WechatArticleStatusResponse status(
			@PathVariable String siteCode,
			@PathVariable long articleId,
			@Parameter(hidden = true) Authentication authentication) {
		WechatArticleStatusView view = statuses.status(siteCode, actorId(authentication), articleId);
		return mapper.toResponse(view);
	}

	private ResponseEntity<WechatJobResponse> accepted(String siteCode, WechatJobView job) {
		return ResponseEntity.accepted()
				.location(URI.create("/api/admin/sites/" + siteCode + "/wechat/jobs/" + job.jobId()))
				.body(mapper.toResponse(job));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
