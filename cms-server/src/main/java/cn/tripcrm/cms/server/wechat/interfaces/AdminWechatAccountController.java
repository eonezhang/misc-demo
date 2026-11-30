package cn.tripcrm.cms.server.wechat.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.wechat.application.WechatAccountAdministration;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatAccountResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatAccountSettingsRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatVerificationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 公众号账号端点：密钥只来自部署配置，这里只暴露掩码与非敏感设置。 */
@Tag(name = "后台-公众号账号", description = "公众号账号状态、非敏感设置与凭证验证")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_WECHAT_REQUEST")
@RestController
public class AdminWechatAccountController {

	private final WechatAccountAdministration accounts;
	private final CurrentStaffAccount currentStaffAccount;
	private final WechatWebMapper mapper;

	public AdminWechatAccountController(WechatAccountAdministration accounts,
			CurrentStaffAccount currentStaffAccount, WechatWebMapper mapper) {
		this.accounts = accounts;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "读取公众号账号", description = "读取本站公众号绑定状态、掩码 appId、设置与本地发布配额。需要本站成员身份。")
	@GetMapping("/api/admin/sites/{siteCode}/wechat/account")
	public WechatAccountResponse read(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toResponse(accounts.read(siteCode, actorId(authentication)));
	}

	@Operation(summary = "更新公众号设置", description = "更新启用状态、默认作者与留言设置，必须携带账号版本。需要 wechat:accountManage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/wechat/account/settings")
	public WechatAccountResponse updateSettings(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Valid @RequestBody WechatAccountSettingsRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toResponse(accounts.updateSettings(siteCode, actorId(authentication),
				mapper.toCommand(request)));
	}

	@Operation(summary = "验证公众号凭证", description = "主动刷新 token 验证 appId/appSecret 与 IP 白名单。失败以 verified=false 与错误码表达。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "CsrfToken")
	@PostMapping("/api/admin/sites/{siteCode}/wechat/account/verifications")
	public WechatVerificationResponse verify(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toResponse(accounts.verify(siteCode, actorId(authentication)));
	}

	private long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
