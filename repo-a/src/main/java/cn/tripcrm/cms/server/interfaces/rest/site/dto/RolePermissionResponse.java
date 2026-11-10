package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import cn.tripcrm.cms.server.application.staff.RolePermissionView;

import java.util.List;

/** HTTP 契约：一个内置角色及其权限码。 */
public record RolePermissionResponse(String role, List<String> permissions) {

	public static RolePermissionResponse of(RolePermissionView view) {
		return new RolePermissionResponse(view.role(), view.permissions());
	}
}
