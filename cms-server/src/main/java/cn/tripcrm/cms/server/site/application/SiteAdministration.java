package cn.tripcrm.cms.server.site.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.rbac.application.DefaultRoleInitialization;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 平台级站点管理：建站、列站、启停都属于站点之外的 SUPER_ADMIN（ADR-0004）。
 * 紧密相关的用例聚合成一个应用服务，而不是一个用例一个类。
 */
@Service
public class SiteAdministration {

	private final SiteRepository sites;
	private final DefaultRoleInitialization defaultRoles;
	private final Clock clock;

	public SiteAdministration(SiteRepository sites, DefaultRoleInitialization defaultRoles, Clock clock) {
		this.sites = sites;
		this.defaultRoles = defaultRoles;
		this.clock = clock;
	}

	/**
	 * 建站只收标识与名称。siteCode 全局唯一交给库的唯一约束裁定（ADR-0001：仓储层强制隔离）：
	 * 不做 exists-then-save 预检，避免并发下两个请求都通过预检、后一个漏成 500。
	 * 约束冲突由仓储适配器翻译成 SiteAlreadyExistsException，统一回 409。
	 */
	@Transactional
	public Site create(String siteCode, String name) {
		Site site = sites.save(Site.create(siteCode, name, Instant.now(clock)));
		defaultRoles.initialize(site.id());
		return site;
	}

	@Transactional(readOnly = true)
	public List<Site> list() {
		return sites.findAll();
	}

	/** 停用与重新启用是同一动作的两个取值；本期不存在物理删除。 */
	@Transactional
	public Site changeEnabled(String siteCode, boolean enabled) {
		Site site = sites.findByCode(siteCode)
				.orElseThrow(() -> new BusinessException(SiteErrorCode.SITE_NOT_FOUND));
		return sites.save(enabled ? site.enable() : site.disable());
	}
}
