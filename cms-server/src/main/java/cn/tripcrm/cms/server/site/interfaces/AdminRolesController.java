package cn.tripcrm.cms.server.site.interfaces;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.site.domain.SiteRole;
import cn.tripcrm.cms.server.site.interfaces.dto.RolePermissionResponse;
import cn.tripcrm.cms.server.site.interfaces.dto.RolePermissionsUpdateRequest;
import cn.tripcrm.cms.server.staff.application.RoleAdministration;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.StaffErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * 全局角色到权限映射。仅 SUPER_ADMIN 可读可写（URL 层用平台独占权限把关）；
 * 三个内置角色没有创建与删除入口，状态变更方法会得到 405。
 */
@Tag(name = "后台-全局角色与权限", description = "平台全局内置角色与权限映射治理（SUPER_ADMIN 独占）")
@SecurityRequirement(name = "SessionAuth")
@InvalidRequestCode("INVALID_ROLE_PERMISSIONS")
@RestController
public class AdminRolesController {

	private final RoleAdministration roles;
	private final CurrentStaffAccount currentStaffAccount;
	private final SiteWebMapper mapper;

	public AdminRolesController(RoleAdministration roles, CurrentStaffAccount currentStaffAccount,
			SiteWebMapper mapper) {
		this.roles = roles;
		this.currentStaffAccount = currentStaffAccount;
		this.mapper = mapper;
	}

	@Operation(summary = "查询全局角色权限映射列表", description = "查询 ADMIN、EDITOR、AUTHOR 三个内置角色及其持有的权限码。需要平台权限：siteMembership:manage。")
	@GetMapping("/api/admin/roles")
	public List<RolePermissionResponse> list() {
		return roles.findAll().stream().map(mapper::toRoleResponse).toList();
	}

	@Operation(summary = "全量替换角色的权限映射", description = "整组替换指定内置角色的权限集合。需要平台权限：siteMembership:manage。状态变更需携带 CSRF Token。")
	@SecurityRequirement(name = "SessionAuth")
	@SecurityRequirement(name = "CsrfToken")
	@PutMapping("/api/admin/roles/{role}/permissions")
	public RolePermissionResponse replace(
			@Parameter(description = "内置角色名称（ADMIN, EDITOR, AUTHOR）", example = "ADMIN")
			@PathVariable String role,
			@Valid @RequestBody RolePermissionsUpdateRequest request,
			@Parameter(hidden = true) Authentication authentication,
			@Parameter(hidden = true) HttpServletRequest httpRequest) {
		SiteRole siteRole = SiteRole.byName(role)
				.orElseThrow(() -> new BusinessException(StaffErrorCode.ROLE_NOT_FOUND));
		return mapper.toRoleResponse(roles.replace(siteRole, parse(request.permissions()),
				currentStaffAccount.requireAccountBehind(authentication).id(), httpRequest.getRemoteAddr()));
	}

	private Set<Permission> parse(List<String> codes) {
		EnumSet<Permission> permissions = EnumSet.noneOf(Permission.class);
		for (String code : codes) {
			permissions.add(Permission.byCode(code)
					.orElseThrow(() -> BusinessException.invalidField(StaffErrorCode.INVALID_ROLE_PERMISSIONS,
							"permissions", "UNKNOWN_PERMISSION")));
		}
		return permissions;
	}
}
