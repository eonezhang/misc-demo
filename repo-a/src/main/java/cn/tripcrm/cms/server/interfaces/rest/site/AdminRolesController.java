package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.application.staff.RoleAdministration;
import cn.tripcrm.cms.server.application.staff.RoleNotFoundException;
import cn.tripcrm.cms.server.application.staff.UnknownPermissionException;
import cn.tripcrm.cms.server.domain.site.SiteRole;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.RolePermissionResponse;
import cn.tripcrm.cms.server.interfaces.rest.site.dto.RolePermissionsUpdateRequest;
import jakarta.servlet.http.HttpServletRequest;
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
@RestController
public class AdminRolesController {

	private final RoleAdministration roles;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminRolesController(RoleAdministration roles, CurrentStaffAccount currentStaffAccount) {
		this.roles = roles;
		this.currentStaffAccount = currentStaffAccount;
	}

	@GetMapping("/api/admin/roles")
	public List<RolePermissionResponse> list() {
		return roles.findAll().stream().map(RolePermissionResponse::of).toList();
	}

	@PutMapping("/api/admin/roles/{role}/permissions")
	public RolePermissionResponse replace(@PathVariable String role,
			@RequestBody RolePermissionsUpdateRequest request, Authentication authentication,
			HttpServletRequest httpRequest) {
		SiteRole siteRole = SiteRole.byName(role).orElseThrow(() -> new RoleNotFoundException(role));
		if (request == null || request.permissions() == null) {
			throw new InvalidRolePermissionRequestException("permissions", "PERMISSIONS_REQUIRED");
		}
		return RolePermissionResponse.of(roles.replace(siteRole, parse(request.permissions()),
				currentStaffAccount.requireAccountBehind(authentication).id(), httpRequest.getRemoteAddr()));
	}

	private Set<Permission> parse(List<String> codes) {
		EnumSet<Permission> permissions = EnumSet.noneOf(Permission.class);
		for (String code : codes) {
			permissions.add(Permission.byCode(code)
					.orElseThrow(() -> new UnknownPermissionException(code)));
		}
		return permissions;
	}
}
