package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.domain.staff.StaffAccount;

import java.util.List;

/** 后台身份：前端按 permissions 隐藏入口，而不是靠猜角色名。 */
public record StaffIdentityResponse(Long staffAccountId, String username, String platformRole,
		List<String> permissions) {

	public static StaffIdentityResponse of(StaffAccount account) {
		return new StaffIdentityResponse(
				account.id(),
				account.username(),
				account.platformRole() == null ? null : account.platformRole().name(),
				account.permissionCodes());
	}
}
