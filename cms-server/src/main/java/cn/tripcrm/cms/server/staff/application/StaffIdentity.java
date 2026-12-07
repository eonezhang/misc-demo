package cn.tripcrm.cms.server.staff.application;

import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;

import java.util.List;
import java.util.Set;

/** 账号本身 + 它在各个站点上的角色与权限。 */
public record StaffIdentity(StaffAccount account, List<SiteRoleIdentity> sites) {

	public record SiteRoleIdentity(String siteCode, String role, List<String> roles, Set<Permission> permissions) {
	}
}
