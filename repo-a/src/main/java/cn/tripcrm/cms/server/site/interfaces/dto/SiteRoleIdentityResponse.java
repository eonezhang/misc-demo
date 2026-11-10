package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.staff.application.StaffIdentity;
import cn.tripcrm.cms.server.staff.domain.Permission;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** /me 里的一条站点身份：前端只认 permissions，不解析角色名。 */
@Schema(description = "当前账号在特定站点的角色与权限信息")
public record SiteRoleIdentityResponse(
		@Schema(description = "站点标识码", example = "tech-blog")
		String siteCode,
		@Schema(description = "站点角色（ADMIN、EDITOR、AUTHOR）", example = "ADMIN")
		String role,
		@Schema(description = "在本站拥有的权限码列表", example = "[\"article:publish\", \"siteConfig:manage\"]")
		List<String> permissions) {

	public static SiteRoleIdentityResponse of(StaffIdentity.SiteRoleIdentity identity) {
		return new SiteRoleIdentityResponse(identity.siteCode(), identity.role(),
				identity.permissions().stream().map(Permission::code).sorted().toList());
	}
}
