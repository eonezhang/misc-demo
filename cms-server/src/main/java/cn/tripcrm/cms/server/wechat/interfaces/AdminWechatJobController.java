package cn.tripcrm.cms.server.wechat.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobPageView;
import cn.tripcrm.cms.server.wechat.application.WechatJobService;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncJobState;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatJobQueryParams;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatJobResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatJobRetryRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(name = "后台-公众号任务", description = "公众号同步任务的查询与人工重试")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_WECHAT_REQUEST")
@RestController
public class AdminWechatJobController {

	private final WechatJobService jobs;
	private final CurrentStaffAccount currentStaffAccount;
	private final WechatWebMapper mapper;

	public AdminWechatJobController(WechatJobService jobs, CurrentStaffAccount currentStaffAccount,
			WechatWebMapper mapper) {
		this.jobs = jobs;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "分页查询公众号任务", description = "按文章、类型与状态筛选任务。需要 wechat:read 权限。")
	@GetMapping("/api/admin/sites/{siteCode}/wechat/jobs")
	public PageResponse<WechatJobResponse> page(
			@PathVariable String siteCode,
			@Valid @ParameterObject WechatJobQueryParams params,
			@Parameter(hidden = true) Authentication authentication) {
		WechatJobPageView page = jobs.page(siteCode, actorId(authentication), params.articleId(),
				parseOperation(params.operation()), parseState(params.state()), params.page(), params.size());
		return PageResponse.of(page.items().stream().map(mapper::toResponse).toList(), page.total(),
				page.page(), page.size());
	}

	@Operation(summary = "查询公众号任务详情", description = "读取单个任务的状态、尝试次数与安全错误码。需要 wechat:read 权限。")
	@GetMapping("/api/admin/sites/{siteCode}/wechat/jobs/{jobId}")
	public WechatJobResponse get(
			@PathVariable String siteCode,
			@PathVariable long jobId,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toResponse(jobs.get(siteCode, actorId(authentication), jobId));
	}

	@Operation(summary = "人工重试公众号任务", description = "仅 FAILED/UNKNOWN 可重试；UNKNOWN 必须显式确认已核对公众号后台。重试创建新任务。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/wechat/jobs/{jobId}/retries")
	public ResponseEntity<WechatJobResponse> retry(
			@PathVariable String siteCode,
			@PathVariable long jobId,
			@Valid @RequestBody WechatJobRetryRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		WechatJobView job = jobs.retry(siteCode, actorId(authentication), jobId,
				request.confirmUnknownResult(), request.confirmOverwriteRemote());
		return ResponseEntity.accepted()
				.location(URI.create("/api/admin/sites/" + siteCode + "/wechat/jobs/" + job.jobId()))
				.body(mapper.toResponse(job));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}

	private static WechatSyncOperation parseOperation(String value) {
		return value == null || value.isBlank() ? null : WechatSyncOperation.valueOf(value);
	}

	private static WechatSyncJobState parseState(String value) {
		return value == null || value.isBlank() ? null : WechatSyncJobState.valueOf(value);
	}
}
