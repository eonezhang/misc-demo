package cn.tripcrm.cms.server.application.homepage;

import cn.tripcrm.cms.server.application.cache.ConfigurationCache;
import cn.tripcrm.cms.server.application.site.SiteConfigAccessDeniedException;
import cn.tripcrm.cms.server.domain.column.Column;
import cn.tripcrm.cms.server.domain.column.ColumnRepository;
import cn.tripcrm.cms.server.domain.homepage.HomepageLayout;
import cn.tripcrm.cms.server.domain.homepage.HomepageLayoutRepository;
import cn.tripcrm.cms.server.domain.homepage.HomepageLayoutVersionConflictException;
import cn.tripcrm.cms.server.domain.homepage.HomepageModule;
import cn.tripcrm.cms.server.domain.homepage.InvalidHomepageLayoutException;
import cn.tripcrm.cms.server.domain.site.RolePermissionRepository;
import cn.tripcrm.cms.server.domain.site.Site;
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

/**
 * 首页版式的后台读写（工单 13）：读写权限、乐观锁、配置留痕与缓存失效。
 * 模块请求到领域对象的翻译在 {@link HomepageModuleValidator}；
 * 前台聚合在 {@link PublicHomepageAggregation}，两者各自保持单一职责。
 * EDITOR 与 AUDITOR 只有读权限；写入要求 siteConfig:manage（站点 ADMIN）。
 */
@Service
public class HomepageLayoutAdministration {

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final RolePermissionRepository rolePermissions;
	private final ColumnRepository columns;
	private final HomepageLayoutRepository layouts;
	private final HomepageModuleValidator validator;
	private final StaffAccountRepository accounts;
	private final ConfigurationCache cache;
	private final Clock clock;

	public HomepageLayoutAdministration(SiteRepository sites, SiteMembershipRepository memberships,
			RolePermissionRepository rolePermissions, ColumnRepository columns,
			HomepageLayoutRepository layouts, HomepageModuleValidator validator,
			StaffAccountRepository accounts, ConfigurationCache cache, Clock clock) {
		this.sites = sites;
		this.memberships = memberships;
		this.rolePermissions = rolePermissions;
		this.columns = columns;
		this.layouts = layouts;
		this.validator = validator;
		this.accounts = accounts;
		this.cache = cache;
		this.clock = clock;
	}

	/** 后台读取：任何本站成员都能看（EDITOR / AUDITOR 只读）。从未编排过时返回版本 0 的空版式。 */
	@Transactional(readOnly = true)
	public HomepageLayoutView readAsMember(String siteCode, Long actorId) {
		Site site = requireMembership(siteCode, actorId);
		HomepageLayout layout = layouts.findBySite(site.id())
				.orElseGet(() -> HomepageLayout.empty(site.id()));
		return view(site, layout);
	}

	/** 整版替换：expectedVersion 落后即 409；首次写入必须带 0；每次成功写入追加一条留痕。 */
	@Transactional
	public HomepageLayoutView update(String siteCode, Long actorId, HomepageLayoutCommand command) {
		Site site = requireConfigManager(siteCode, actorId);
		if (command.expectedVersion() == null) {
			throw new InvalidHomepageLayoutException("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		long expectedVersion = command.expectedVersion();
		List<HomepageModule> modules = validator.validate(site, command.modules());
		HomepageLayout current = layouts.findBySite(site.id()).orElse(null);
		Instant now = Instant.now(clock);
		try {
			HomepageLayout saved;
			if (current == null) {
				HomepageLayout.empty(site.id()).requireInitialVersion(expectedVersion);
				saved = layouts.insert(HomepageLayout.create(site.id(), modules, actorId, now));
				layouts.appendChange(site.id(), null, modules, actorId, now);
			} else {
				HomepageLayout revised = current.revise(modules, expectedVersion, actorId, now);
				saved = layouts.revise(revised, expectedVersion);
				layouts.appendChange(site.id(), current.modules(), modules, actorId, now);
			}
			cache.invalidate(ConfigurationCache.Region.HOMEPAGE_LAYOUT, site.id());
			return view(site, saved);
		} catch (HomepageLayoutVersionConflictException conflict) {
			throw enrich(conflict);
		}
	}

	private HomepageLayoutView view(Site site, HomepageLayout layout) {
		List<HomepageLayoutView.ModuleView> modules = layout.modules().stream()
				.map(module -> moduleView(site, module))
				.toList();
		return new HomepageLayoutView(layout.version(), layout.updatedAt(), modules);
	}

	private HomepageLayoutView.ModuleView moduleView(Site site, HomepageModule module) {
		return switch (module) {
			case HomepageModule.Latest latest -> new HomepageLayoutView.ModuleView("LATEST", latest.size(),
					columnCodeOf(site, latest.columnId()), null, null);
			case HomepageModule.Column column -> new HomepageLayoutView.ModuleView("COLUMN", column.size(),
					columnCodeOf(site, column.columnId()), column.includeChildren(), null);
			case HomepageModule.Featured featured -> new HomepageLayoutView.ModuleView("FEATURED",
					featured.size(), null, null, featured.articles().stream()
							.map(item -> new HomepageLayoutView.ArticleView(item.articleId(), item.banner()))
							.toList());
		};
	}

	private String columnCodeOf(Site site, Long columnId) {
		return columnId == null ? null
				: columns.findInSite(site.id(), columnId).map(Column::code).orElse(null);
	}

	private HomepageConflictException enrich(HomepageLayoutVersionConflictException conflict) {
		String lastModifiedBy = conflict.lastModifiedBy() == null ? null
				: accounts.findById(conflict.lastModifiedBy()).map(StaffAccount::username).orElse(null);
		return new HomepageConflictException(conflict.currentVersion(), lastModifiedBy);
	}

	private Site requireMembership(String siteCode, Long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		membershipOrNotFound(site, actorId);
		return site;
	}

	private Site requireConfigManager(String siteCode, Long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		SiteMembership membership = membershipOrNotFound(site, actorId);
		if (!rolePermissions.permissionsOf(membership.role()).contains(Permission.SITE_CONFIG_MANAGE)) {
			throw new SiteConfigAccessDeniedException();
		}
		return site;
	}

	private SiteMembership membershipOrNotFound(Site site, Long actorId) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new SiteNotFoundException(site.siteCode()));
	}
}
