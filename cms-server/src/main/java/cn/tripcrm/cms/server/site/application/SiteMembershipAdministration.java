package cn.tripcrm.cms.server.site.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.rbac.application.MembershipRoleOperations;
import cn.tripcrm.cms.server.rbac.application.SitePermissionQuery;
import cn.tripcrm.cms.server.staff.application.StaffAuditTrail;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import cn.tripcrm.cms.server.site.domain.SiteMembership;
import cn.tripcrm.cms.server.site.domain.SiteMembershipRepository;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.site.domain.SiteRole;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffAuditEventType;
import cn.tripcrm.cms.server.staff.domain.StaffErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 站点成员管理。SUPER_ADMIN（持平台独占的 siteMembership:manage）可触达任何站点；
 * 站点 ADMIN（持 staffAccount:manage）只能触达本站，非成员一律 404。
 */
@Service
public class SiteMembershipAdministration {

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final StaffAccountRepository accounts;
	private final SitePermissionQuery rolePermissions;
	private final MembershipRoleOperations memberRoles;
	private final StaffAuditTrail audit;
	private final Clock clock;

	public SiteMembershipAdministration(SiteRepository sites, SiteMembershipRepository memberships,
			StaffAccountRepository accounts, SitePermissionQuery rolePermissions, MembershipRoleOperations memberRoles,
			StaffAuditTrail audit,
			Clock clock) {
		this.sites = sites;
		this.memberships = memberships;
		this.accounts = accounts;
		this.rolePermissions = rolePermissions;
		this.memberRoles = memberRoles;
		this.audit = audit;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<SiteMemberView> members(String siteCode, Long actorId) {
		Access access = authorise(siteCode, actorId);
		List<SiteMembership> rows = memberships.findAllBySite(access.site().id());
		Map<Long, StaffAccount> accountById = accounts
				.findAllById(rows.stream().map(SiteMembership::staffAccountId).distinct().toList())
				.stream().collect(Collectors.toMap(StaffAccount::id, Function.identity()));
		Map<Long, List<String>> rolesByAccount = rolePermissions.rolesByAccount(access.site().id());
		return rows.stream()
				.filter(row -> accountById.containsKey(row.staffAccountId()))
				.map(row -> view(row.staffAccountId(), accountById.get(row.staffAccountId()).username(),
						row.createdAt(), rolesByAccount.getOrDefault(row.staffAccountId(), List.of())))
				.sorted(Comparator.comparing(SiteMemberView::username))
				.toList();
	}

	@Transactional
	public SiteMemberView assign(String siteCode, Long staffAccountId, SiteRole role, Long actorId,
			String clientIp) {
		Access access = authorise(siteCode, actorId);
		memberRoles.lockSite(access.site().id());
		access = authorise(siteCode, actorId);
		StaffAccount target = accounts.findById(staffAccountId)
				.orElseThrow(() -> new BusinessException(StaffErrorCode.STAFF_ACCOUNT_NOT_FOUND));
		if (target.platformRole() != null) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		SiteMembership existing = memberships
				.findBySiteAndStaffAccount(access.site().id(), staffAccountId).orElse(null);
		if (existing == null && !access.platformAdmin()) {
			// 站点 ADMIN 只能调整已在站内的人；把人拉进站点是 SUPER_ADMIN 的权力。
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		SiteMembership saved;
		if (existing == null) {
			saved = memberships.save(SiteMembership.create(access.site().id(), staffAccountId,
					Instant.now(clock)));
			audit.record(StaffAuditEventType.MEMBERSHIP_ASSIGNED, access.actor(), target.id(), target.username(),
					clientIp);
		} else {
			saved = existing;
		}
		memberRoles.replaceWithBuiltIn(siteCode, access.site().id(), actorId, staffAccountId, role.name(), clientIp);
		return view(saved.staffAccountId(), target.username(), saved.createdAt(),
				rolePermissions.of(access.site().id(), saved.staffAccountId()).roles());
	}

	@Transactional
	public void remove(String siteCode, Long staffAccountId, Long actorId, String clientIp) {
		Access access = authorise(siteCode, actorId);
		memberRoles.lockSite(access.site().id());
		access = authorise(siteCode, actorId);
		SiteMembership membership = memberships
				.findBySiteAndStaffAccount(access.site().id(), staffAccountId)
				.orElseThrow(() -> new BusinessException(SiteErrorCode.MEMBER_NOT_FOUND));
		StaffAccount target = accounts.findById(staffAccountId).orElse(null);
		memberships.delete(membership);
		if (target == null) {
			audit.record(StaffAuditEventType.MEMBERSHIP_REMOVED, access.actor(), null, null, clientIp);
		} else {
			audit.record(StaffAuditEventType.MEMBERSHIP_REMOVED, access.actor(), target.id(), target.username(),
					clientIp);
		}
	}

	private Access authorise(String siteCode, Long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new BusinessException(SiteErrorCode.SITE_NOT_FOUND));
		StaffAccount actor = accounts.findById(actorId)
				.orElseThrow(() -> new IllegalStateException("the authenticated staff account disappeared"));
		if (actor.permissionCodes().contains(Permission.SITE_MEMBERSHIP_MANAGE.code())) {
			return new Access(site, actor, true);
		}
		memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new BusinessException(SiteErrorCode.SITE_NOT_FOUND));
		if (!rolePermissions.permissionsOf(site.id(), actorId).contains(Permission.STAFF_ACCOUNT_MANAGE)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return new Access(site, actor, false);
	}

	private SiteMemberView view(long accountId, String username, Instant joinedAt, List<String> roleCodes) {
		return new SiteMemberView(accountId, username, roleCodes.size() == 1 ? roleCodes.getFirst() : null,
				roleCodes, joinedAt);
	}

	private record Access(Site site, StaffAccount actor, boolean platformAdmin) {
	}
}
