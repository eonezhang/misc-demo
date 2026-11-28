package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.site.domain.RolePermissionRepository;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import cn.tripcrm.cms.server.site.domain.SiteMembership;
import cn.tripcrm.cms.server.site.domain.SiteMembershipRepository;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.staff.domain.Permission;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 统一的站点成员与 RBAC 权限校验守护：
 * <p>多站点安全策略：不是本站成员一律 404（不泄露站点是否存在），
 * 是成员但缺少所需 Permission 时抛出统一的拒绝异常（403）。
 */
@Component
public class SiteContextAuthorizer {

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final RolePermissionRepository rolePermissions;

	public SiteContextAuthorizer(SiteRepository sites, SiteMembershipRepository memberships,
			RolePermissionRepository rolePermissions) {
		this.sites = sites;
		this.memberships = memberships;
		this.rolePermissions = rolePermissions;
	}

	/** 要求必须是本站成员；非成员 404。 */
	public Site requireMember(String siteCode, long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new BusinessException(SiteErrorCode.SITE_NOT_FOUND));
		membershipOrNotFound(site, actorId);
		return site;
	}

	/** 要求本站成员且具备指定权限；非成员 404，缺权限 403。 */
	public Site requirePermission(String siteCode, long actorId, Permission required) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new BusinessException(SiteErrorCode.SITE_NOT_FOUND));
		SiteMembership membership = membershipOrNotFound(site, actorId);
		if (!rolePermissions.permissionsOf(membership.role()).contains(required)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return site;
	}

	/** 具备权限判定。 */
	public boolean hasPermission(Site site, long actorId, Permission permission) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.map(membership -> rolePermissions.permissionsOf(membership.role()).contains(permission))
				.orElse(false);
	}

	/** 查询成员信息，非成员抛 404。 */
	public SiteMembership membershipOrNotFound(Site site, long actorId) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new BusinessException(SiteErrorCode.SITE_NOT_FOUND));
	}

	/** 可选查询成员关系。 */
	public Optional<SiteMembership> findMembership(Long siteId, Long actorId) {
		return memberships.findBySiteAndStaffAccount(siteId, actorId);
	}
}
