package cn.tripcrm.cms.server.staff.interfaces.dto;

import cn.tripcrm.cms.server.site.interfaces.dto.SiteRoleIdentityResponse;
import cn.tripcrm.cms.server.staff.application.StaffIdentity;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;

import java.util.List;

/** 后台身份：前端按 permissions 隐藏入口，而不是靠猜角色名。 */
public record StaffIdentityResponse(Long staffAccountId, String username, String platformRole,
		List<String> permissions, List<SiteRoleIdentityResponse> sites) {

	public static StaffIdentityResponse of(StaffIdentity identity) {
		StaffAccount account = identity.account();
		return new StaffIdentityResponse(
				account.id(),
				account.username(),
				account.platformRole() == null ? null : account.platformRole().name(),
				account.permissionCodes(),
				identity.sites().stream().map(SiteRoleIdentityResponse::of).toList());
	}
}
