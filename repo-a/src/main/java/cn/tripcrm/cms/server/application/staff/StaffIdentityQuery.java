package cn.tripcrm.cms.server.application.staff;

import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.domain.site.RolePermissionRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteMembership;
import cn.tripcrm.cms.server.domain.site.SiteMembershipRepository;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.domain.site.SiteRole;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** /me 的读模型：平台权限与"我在每个站点上的角色和权限"一次交出，前端据此隐藏入口。 */
@Service
public class StaffIdentityQuery {

	private final CurrentStaffAccount currentStaffAccount;
	private final SiteMembershipRepository memberships;
	private final SiteRepository sites;
	private final RolePermissionRepository rolePermissions;

	public StaffIdentityQuery(CurrentStaffAccount currentStaffAccount, SiteMembershipRepository memberships,
			SiteRepository sites, RolePermissionRepository rolePermissions) {
		this.currentStaffAccount = currentStaffAccount;
		this.memberships = memberships;
		this.sites = sites;
		this.rolePermissions = rolePermissions;
	}

	@Transactional(readOnly = true)
	public StaffIdentity identityOf(Authentication authentication) {
		StaffAccount account = currentStaffAccount.requireAccountBehind(authentication);
		List<SiteMembership> mine = memberships.findAllByStaffAccount(account.id());
		Map<Long, Site> siteById = sites.findAllByIds(mine.stream().map(SiteMembership::siteId).distinct().toList())
				.stream().collect(Collectors.toMap(Site::id, Function.identity()));
		Map<SiteRole, Set<Permission>> permissionsByRole = rolePermissions.findAll();
		List<StaffIdentity.SiteRoleIdentity> siteRoles = mine.stream()
				.filter(membership -> siteById.containsKey(membership.siteId()))
				.map(membership -> new StaffIdentity.SiteRoleIdentity(
						siteById.get(membership.siteId()).siteCode(),
						membership.role().name(),
						permissionsByRole.getOrDefault(membership.role(), Set.of())))
				.sorted(Comparator.comparing(StaffIdentity.SiteRoleIdentity::siteCode))
				.toList();
		return new StaffIdentity(account, siteRoles);
	}
}
