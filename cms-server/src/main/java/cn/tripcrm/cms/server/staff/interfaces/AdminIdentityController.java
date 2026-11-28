package cn.tripcrm.cms.server.staff.interfaces;

import cn.tripcrm.cms.server.staff.application.StaffIdentityQuery;
import cn.tripcrm.cms.server.staff.interfaces.dto.StaffIdentityResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-身份认证", description = "后台员工会话登录与当前登录态信息")
@SecurityRequirement(name = "SessionAuth")
@RestController
public class AdminIdentityController {

	private final StaffIdentityQuery identities;
	private final StaffWebMapper mapper;

	public AdminIdentityController(StaffIdentityQuery identities, StaffWebMapper mapper) {
		this.identities = identities;
		this.mapper = mapper;
	}

	@Operation(summary = "获取当前登录员工身份与权限", description = "获取当前登录账号的 ID、用户名、全局平台角色/权限以及加入的所有站点角色与权限列表。前端根据返回的 permissions 控制按钮与入口展示。")
	@GetMapping("/api/admin/me")
	public StaffIdentityResponse me(@Parameter(hidden = true) Authentication authentication) {
		return mapper.toIdentityResponse(identities.identityOf(authentication));
	}
}
