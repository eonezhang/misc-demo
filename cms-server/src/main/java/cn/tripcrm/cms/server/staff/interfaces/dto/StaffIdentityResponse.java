package cn.tripcrm.cms.server.staff.interfaces.dto;

import cn.tripcrm.cms.server.site.interfaces.dto.SiteRoleIdentityResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 后台身份：前端按 permissions 隐藏入口，而不是靠猜角色名。 */
@Schema(description = "当前登录员工的个人身份与权限信息")
public record StaffIdentityResponse(
		@Schema(description = "员工账号 ID", example = "1001")
		Long staffAccountId,
		@Schema(description = "登录用户名", example = "superadmin")
		String username,
		@Schema(description = "全局平台角色（如 SUPER_ADMIN，非平台超管为 null）", example = "SUPER_ADMIN")
		String platformRole,
		@Schema(description = "全局平台权限码列表（平台独占操作判断使用）", example = "[\"site:create\", \"site:disable\", \"siteMembership:manage\"]")
		List<String> permissions,
		@Schema(description = "该账号加入的所有站点及其在各站的角色与权限")
		List<SiteRoleIdentityResponse> sites) {
}
