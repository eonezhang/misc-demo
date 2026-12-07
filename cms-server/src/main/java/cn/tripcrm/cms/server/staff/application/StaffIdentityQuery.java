package cn.tripcrm.cms.server.staff.application;

import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.rbac.application.SitePermissionQuery;
import cn.tripcrm.cms.server.rbac.application.SitePermissionQuery.SitePermissions;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteMembership;
import cn.tripcrm.cms.server.site.domain.SiteMembershipRepository;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** /me 的读模型：平台权限与"我在每个站点上的角色和权限"一次交出，前端据此隐藏入口。 */
@Service
public class StaffIdentityQuery {

	private final CurrentStaffAccount currentStaffAccount;
	private final SiteMembershipRepository memberships;
	private final SiteRepository sites;
	private final SitePermissionQuery rolePermissions;

	public StaffIdentityQuery(CurrentStaffAccount currentStaffAccount, SiteMembershipRepository memberships,
			SiteRepository sites, SitePermissionQuery rolePermissions) {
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
		List<StaffIdentity.SiteRoleIdentity> siteRoles = mine.stream()
				.filter(membership -> siteById.containsKey(membership.siteId()))
				.map(membership -> identityOf(siteById.get(membership.siteId()), account.id()))
				.sorted(Comparator.comparing(StaffIdentity.SiteRoleIdentity::siteCode))
				.toList();
		return new StaffIdentity(account, siteRoles);
	}

	private StaffIdentity.SiteRoleIdentity identityOf(Site site, long accountId) {
		SitePermissions permissions = rolePermissions.of(site.id(), accountId);
		String role = permissions.roles().size() == 1 ? permissions.roles().getFirst() : null;
		return new StaffIdentity.SiteRoleIdentity(site.siteCode(), role, permissions.roles(), permissions.permissions());
	}
}
