package cn.tripcrm.cms.server.application.site;

import cn.tripcrm.cms.server.domain.site.RolePermissionRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteConfigChange;
import cn.tripcrm.cms.server.domain.site.SiteConfigChangeRepository;
import cn.tripcrm.cms.server.domain.site.SiteConfigItem;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigRepository;
import cn.tripcrm.cms.server.domain.site.SiteConfigValue;
import cn.tripcrm.cms.server.domain.site.SiteConfigVersionConflictException;
import cn.tripcrm.cms.server.domain.site.SiteMembership;
import cn.tripcrm.cms.server.domain.site.SiteMembershipRepository;
import cn.tripcrm.cms.server.domain.site.SiteNotFoundException;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 站点配置的读写用例。授权在这里而不是 URL 匹配上：读取要求"是本站成员"，
 * 写入还要求角色持有 siteConfig:manage；不是本站成员统一 404，不泄露站点是否存在。
 */
@Service
public class SiteConfigAdministration {

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final RolePermissionRepository rolePermissions;
	private final SiteConfigRepository items;
	private final SiteConfiguration publicConfig;
	private final SiteConfigChangeRepository changes;
	private final StaffAccountRepository accounts;
	private final Clock clock;

	public SiteConfigAdministration(SiteRepository sites, SiteMembershipRepository memberships,
			RolePermissionRepository rolePermissions, SiteConfigRepository items, SiteConfiguration publicConfig,
			SiteConfigChangeRepository changes, StaffAccountRepository accounts, Clock clock) {
		this.sites = sites;
		this.memberships = memberships;
		this.rolePermissions = rolePermissions;
		this.items = items;
		this.publicConfig = publicConfig;
		this.changes = changes;
		this.accounts = accounts;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<SiteConfigItem> readAsMember(String siteCode, Long actorId) {
		Site site = requireMembership(siteCode, actorId);
		return items.findAll(site.id());
	}

	/** 公开读：闸门（站点存在且启用）已由公开路径的过滤器完成，这里只取本站配置。 */
	@Transactional(readOnly = true)
	public List<SiteConfigItem> readPublicly(Site site) {
		return publicConfig.itemsOf(site.id());
	}

	/**
	 * 单键写入：值先按键的规则校验，再按 expectedVersion 推进，最后追加一条留痕。
	 * 两个动作在同一事务里，留痕不会与配置值脱节；配置项不存在时版本视为 0。
	 */
	@Transactional
	public SiteConfigItem update(String siteCode, Long actorId, SiteConfigKey key, SiteConfigValue value,
			long expectedVersion) {
		Site site = requireConfigManager(siteCode, actorId);
		Instant now = Instant.now(clock);
		SiteConfigItem current = items.find(site.id(), key).orElse(null);
		try {
			SiteConfigItem saved = current == null
					? insertFirstValue(site, actorId, key, value, expectedVersion, now)
					: reviseCurrent(site, current, actorId, value, expectedVersion, now);
			changes.append(site.id(), new SiteConfigChange(key,
					current == null ? null : current.value(), value, actorId, now));
			publicConfig.invalidate(site.id());
			return saved;
		} catch (SiteConfigVersionConflictException conflict) {
			throw enrich(conflict);
		}
	}

	@Transactional(readOnly = true)
	public SiteConfigChangePage changeHistory(String siteCode, Long actorId, int page, int size) {
		Site site = requireMembership(siteCode, actorId);
		List<SiteConfigChange> history = changes.findPage(site.id(), page, size);
		Map<Long, String> usernames = usernamesOf(history);
		List<SiteConfigChangeView> views = history.stream()
				.map(change -> new SiteConfigChangeView(change.key(), change.oldValue(), change.newValue(),
						usernames.get(change.changedBy()), change.changedAt()))
				.toList();
		return new SiteConfigChangePage(views, changes.count(site.id()));
	}

	private SiteConfigItem insertFirstValue(Site site, Long actorId, SiteConfigKey key, SiteConfigValue value,
			long expectedVersion, Instant now) {
		if (expectedVersion != 0) {
			throw new SiteConfigVersionConflictException(key, expectedVersion, 0, null);
		}
		return items.insert(site.id(), SiteConfigItem.create(key, value, actorId, now));
	}

	private SiteConfigItem reviseCurrent(Site site, SiteConfigItem current, Long actorId, SiteConfigValue value,
			long expectedVersion, Instant now) {
		SiteConfigItem revised = current.revise(value, expectedVersion, actorId, now);
		items.revise(site.id(), revised, expectedVersion);
		return revised;
	}

	/** 领域只知道账号 id，409 的响应要给人看，所以用户名在这里补上。 */
	private SiteConfigConflictException enrich(SiteConfigVersionConflictException conflict) {
		String lastModifiedBy = conflict.lastModifiedBy() == null ? null
				: accounts.findById(conflict.lastModifiedBy()).map(StaffAccount::username).orElse(null);
		return new SiteConfigConflictException(conflict.key(), conflict.currentVersion(), lastModifiedBy);
	}

	private Map<Long, String> usernamesOf(List<SiteConfigChange> history) {
		return accounts.findAllById(history.stream().map(SiteConfigChange::changedBy).distinct().toList()).stream()
				.collect(Collectors.toMap(StaffAccount::id, StaffAccount::username, (first, second) -> first));
	}

	private Site requireMembership(String siteCode, Long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		membershipOrNotFound(site, actorId);
		return site;
	}

	private Site requireConfigManager(String siteCode, Long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		SiteMembership membership = membershipOrNotFound(site, actorId);
		// 角色的权力来自库里的映射，不来自角色名：编辑映射后立刻生效（工单 04）。
		if (!rolePermissions.permissionsOf(membership.role()).contains(Permission.SITE_CONFIG_MANAGE)) {
			throw new SiteConfigAccessDeniedException();
		}
		return site;
	}

	/** 不是本站成员与站点不存在一样处理：都是 404，不泄露"这个站点有别人"。 */
	private SiteMembership membershipOrNotFound(Site site, Long actorId) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new SiteNotFoundException(site.siteCode()));
	}
}
