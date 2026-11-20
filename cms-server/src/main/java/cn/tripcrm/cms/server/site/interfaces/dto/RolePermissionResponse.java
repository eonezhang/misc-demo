package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.staff.application.RolePermissionView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** HTTP 契约：一个内置角色及其权限码。 */
@Schema(description = "角色与权限映射响应")
public record RolePermissionResponse(
		@Schema(description = "内置角色名称（ADMIN、EDITOR、AUTHOR）", example = "ADMIN")
		String role,
		@Schema(description = "该角色持有的权限码列表", example = "[\"site:view\", \"article:publish\"]")
		List<String> permissions) {

	public static RolePermissionResponse of(RolePermissionView view) {
		return new RolePermissionResponse(view.role(), view.permissions());
	}
}
