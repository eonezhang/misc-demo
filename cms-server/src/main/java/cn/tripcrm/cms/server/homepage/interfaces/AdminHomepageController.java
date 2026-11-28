package cn.tripcrm.cms.server.homepage.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.homepage.application.HomepageLayoutAdministration;
import cn.tripcrm.cms.server.homepage.interfaces.dto.HomepageLayoutResponse;
import cn.tripcrm.cms.server.homepage.interfaces.dto.UpdateHomepageLayoutRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页版式的后台端点：读要求本站成员（EDITOR / AUDITOR 只读），
 * 整版写入要求 siteConfig:manage（站点 ADMIN），非成员 404、无权限 403。
 */
@Tag(name = "后台-首页排版", description = "站点首页版式模块配置管理")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_HOMEPAGE_LAYOUT")
@RestController
public class AdminHomepageController {

	private final HomepageLayoutAdministration layouts;
	private final CurrentStaffAccount currentStaffAccount;
	private final HomepageWebMapper mapper;

	public AdminHomepageController(HomepageLayoutAdministration layouts,
			CurrentStaffAccount currentStaffAccount, HomepageWebMapper mapper) {
		this.layouts = layouts;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "查询后台首页版式配置", description = "查询指定站点当前生效的首页版式模块定义。操作人必须是本站成员或 SUPER_ADMIN。")
	@GetMapping("/api/admin/sites/{siteCode}/homepage")
	public HomepageLayoutResponse read(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toLayoutResponse(layouts.readAsMember(siteCode, actorId(authentication)));
	}

	@Operation(summary = "整版保存首页版式配置", description = "整版更新指定站点的首页版式模块顺序与参数。需要 expectedVersion 乐观锁版本号，需要本站 siteConfig:manage 权限。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/sites/{siteCode}/homepage")
	public HomepageLayoutResponse update(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Valid @RequestBody UpdateHomepageLayoutRequest request,
			@Parameter(hidden = true) Authentication authentication) {
		return mapper.toLayoutResponse(layouts.update(siteCode, actorId(authentication), mapper.toCommand(request)));
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
