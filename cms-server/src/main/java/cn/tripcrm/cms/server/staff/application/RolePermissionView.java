package cn.tripcrm.cms.server.staff.application;

import cn.tripcrm.cms.server.site.domain.SiteRole;
import cn.tripcrm.cms.server.staff.domain.Permission;

import java.util.List;
import java.util.Set;

/** 角色到权限映射的读模型：前端只认权限码，不解析枚举顺序。 */
public record RolePermissionView(String role, List<String> permissions) {

	public static RolePermissionView of(SiteRole role, Set<Permission> permissions) {
		return new RolePermissionView(role.name(), permissions.stream().map(Permission::code).sorted().toList());
	}
}
