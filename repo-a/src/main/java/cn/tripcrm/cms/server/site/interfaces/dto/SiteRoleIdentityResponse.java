package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.staff.application.StaffIdentity;
import cn.tripcrm.cms.server.staff.domain.Permission;

import java.util.List;

/** /me 里的一条站点身份：前端只认 permissions，不解析角色名。 */
public record SiteRoleIdentityResponse(String siteCode, String role, List<String> permissions) {

	public static SiteRoleIdentityResponse of(StaffIdentity.SiteRoleIdentity identity) {
		return new SiteRoleIdentityResponse(identity.siteCode(), identity.role(),
				identity.permissions().stream().map(Permission::code).sorted().toList());
	}
}
