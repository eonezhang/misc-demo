package cn.tripcrm.cms.server.wechat.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.wechat.application.WechatImportService;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatRemoteDetailView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatRemotePageView;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatImportRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatJobResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatRemoteArticleQueryParams;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatRemoteArticleResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatRemoteDetailResponse;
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

/** 入站导入端点：只读远程列表/详情 + 创建导入任务（202），密文凭证不参与任何请求。 */
@Tag(name = "后台-公众号导入", description = "从公众号草稿箱或发布列表导入文章为 CMS 草稿")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_WECHAT_REQUEST")
@RestController
public class AdminWechatImportController {

	private final WechatImportService imports;
	private final CurrentStaffAccount currentStaffAccount;
	private final WechatWebMapper mapper;

	public AdminWechatImportController(WechatImportService imports, CurrentStaffAccount currentStaffAccount,
			WechatWebMapper mapper) {
		this.imports = imports;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "拉取公众号远程文章列表", description = "只读代理公众号草稿箱或发布列表；size 上限 20。需要 wechat:import 权限。")
	@GetMapping("/api/admin/sites/{siteCode}/wechat/remote-articles")
	public PageResponse<WechatRemoteArticleResponse> list(
			@PathVariable String siteCode,
			@Valid @ParameterObject WechatRemoteArticleQueryParams params,
			@Parameter(hidden = true) Authentication authentication) {
		WechatRemotePageView page = imports.list(siteCode, actorId(authentication),
				WechatRemoteSource.valueOf(params.source().strip()), params.page(), params.size());
		return PageResponse.of(page.items().stream().map(mapper::toResponse).toList(), page.total(),
				page.page(), page.size());
	}

	@Operation(summary = "读取公众号远程文章详情", description = "正文以净化后的 Markdown 文本返回，仅用于导入前对照。需要 wechat:import 权限。")
	@GetMapping("/api/admin/sites/{siteCode}/wechat/remote-articles/{source}/{sourceId}")
	public WechatRemoteDetailResponse detail(
			@PathVariable String siteCode,
			@OneOf(values = {"DRAFT", "PUBLISHED"}, ignoreCase = false,
					message = "{validation.WECHAT_IMPORT_SOURCE_INVALID}") @PathVariable String source,
			@PathVariable String sourceId,
			@Parameter(hidden = true) Authentication authentication) {
		WechatRemoteDetailView view = imports.detail(siteCode, actorId(authentication),
				WechatRemoteSource.valueOf(source), sourceId);
		return mapper.toResponse(view);
	}

	@Operation(summary = "导入公众号文章为 CMS 草稿", description = "创建导入任务并返回 202；图片本地化后由文章应用服务建草稿。需要 wechat:import 与 article:create 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/wechat/imports")
	public ResponseEntity<WechatJobResponse> start(
			@PathVariable String siteCode,
			@Valid @RequestBody WechatImportRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		WechatJobView job = imports.start(siteCode, actorId(authentication), mapper.toCommand(request));
		return ResponseEntity.accepted()
				.location(URI.create("/api/admin/sites/" + siteCode + "/wechat/jobs/" + job.jobId()))
				.body(mapper.toResponse(job));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
