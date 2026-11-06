package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.site.RolePermissionRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteMembership;
import cn.tripcrm.cms.server.domain.site.SiteMembershipRepository;
import cn.tripcrm.cms.server.domain.site.SiteNotFoundException;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.domain.staff.Permission;
import org.springframework.stereotype.Component;

/**
 * 文章相关用例共用的站点边界：不是本站成员一律 404（不泄露站点是否存在），
 * 是成员但没有所需 Permission 时 403。判定只看 Permission，不看 Role 名。
 */
@Component
public class ArticleSiteAccess {

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final RolePermissionRepository rolePermissions;

	public ArticleSiteAccess(SiteRepository sites, SiteMembershipRepository memberships,
			RolePermissionRepository rolePermissions) {
		this.sites = sites;
		this.memberships = memberships;
		this.rolePermissions = rolePermissions;
	}

	/** 只要求是本站成员；非成员 404。 */
	public Site requireMember(String siteCode, long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		membershipOrNotFound(site, actorId);
		return site;
	}

	/** 成员校验与权限校验合成一次成员查询；非成员 404，缺权限 403。 */
	public Site requirePermission(String siteCode, long actorId, Permission required) {
		return requirePermission(siteCode, actorId, required, new ArticleAccessDeniedException());
	}

	/** 审核类权限（approve / reject / reviewRecord:read）的拒绝保持同一 403 错误体。 */
	public Site requireReviewPermission(String siteCode, long actorId, Permission required) {
		return requirePermission(siteCode, actorId, required, new ReviewAccessDeniedException());
	}

	private Site requirePermission(String siteCode, long actorId, Permission required,
			RuntimeException denial) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		SiteMembership membership = membershipOrNotFound(site, actorId);
		if (!rolePermissions.permissionsOf(membership.role()).contains(required)) {
			throw denial;
		}
		return site;
	}

	public boolean hasPermission(Site site, long actorId, Permission permission) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.map(membership -> rolePermissions.permissionsOf(membership.role()).contains(permission))
				.orElse(false);
	}

	private SiteMembership membershipOrNotFound(Site site, long actorId) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new SiteNotFoundException(site.siteCode()));
	}
}
