package cn.tripcrm.cms.server.application.staff;

import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;

import java.util.List;
import java.util.Set;

/** 账号本身 + 它在各个站点上的角色与权限。 */
public record StaffIdentity(StaffAccount account, List<SiteRoleIdentity> sites) {

	public record SiteRoleIdentity(String siteCode, String role, Set<Permission> permissions) {
	}
}
