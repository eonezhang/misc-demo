package cn.tripcrm.cms.server.site.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigChange;
import cn.tripcrm.cms.server.site.domain.SiteConfigChangeRepository;
import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigRepository;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import cn.tripcrm.cms.server.staff.domain.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 站点配置的读写用例。授权在这里而不是 URL 匹配上：读取要求"是本站成员"，
 * 写入还要求角色持有 siteConfig:manage；不是本站成员统一 404，不泄露站点是否存在。
 */
@Service
public class SiteConfigAdministration {

	private final SiteContextAuthorizer authorizer;
	private final SiteConfigRepository items;
	private final SiteConfiguration publicConfig;
	private final SiteConfigChangeRepository changes;
	private final StaffUsernameResolver usernameResolver;
	private final Clock clock;

	public SiteConfigAdministration(SiteContextAuthorizer authorizer,
			SiteConfigRepository items, SiteConfiguration publicConfig,
			SiteConfigChangeRepository changes, StaffUsernameResolver usernameResolver, Clock clock) {
		this.authorizer = authorizer;
		this.items = items;
		this.publicConfig = publicConfig;
		this.changes = changes;
		this.usernameResolver = usernameResolver;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<SiteConfigItem> readAsMember(String siteCode, Long actorId) {
		Site site = authorizer.requireMember(siteCode, actorId);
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
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.SITE_CONFIG_MANAGE);
		Instant now = Instant.now(clock);
		SiteConfigItem current = items.find(site.id(), key).orElse(null);
		try {
			SiteConfigItem saved;
			SiteConfigValue previousValue;
			if (current == null) {
				saved = insertFirstValue(site, actorId, key, value, expectedVersion, now);
				previousValue = null;
			} else {
				saved = reviseCurrent(site, current, actorId, value, expectedVersion, now);
				previousValue = current.value();
			}
			changes.append(site.id(), new SiteConfigChange(key, previousValue, value, actorId, now));
			publicConfig.invalidate(site.id());
			return saved;
		} catch (BusinessException ex) {
			throw enrichIfConflict(ex);
		}
	}

	@Transactional(readOnly = true)
	public SiteConfigChangePage changeHistory(String siteCode, Long actorId, int page, int size) {
		Site site = authorizer.requireMember(siteCode, actorId);
		List<SiteConfigChange> history = changes.findPage(site.id(), page, size);
		Map<Long, String> usernames = usernameResolver.resolveAll(
				history.stream().map(SiteConfigChange::changedBy).toList());
		List<SiteConfigChangeView> views = history.stream()
				.map(change -> new SiteConfigChangeView(change.key(), change.oldValue(), change.newValue(),
						usernames.get(change.changedBy()), change.changedAt()))
				.toList();
		return new SiteConfigChangePage(views, changes.count(site.id()));
	}

	private SiteConfigItem insertFirstValue(Site site, Long actorId, SiteConfigKey key, SiteConfigValue value,
			long expectedVersion, Instant now) {
		if (expectedVersion != 0) {
			throw new BusinessException(SiteErrorCode.CONFIG_VERSION_CONFLICT, key.code(), 0L, null);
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
	private BusinessException enrichIfConflict(BusinessException ex) {
		if (!ex.is(SiteErrorCode.CONFIG_VERSION_CONFLICT)) {
			return ex;
		}
		Long modifierId = ex.arg("lastModifiedBy") instanceof Long id ? id : null;
		return ex.withArg("lastModifiedBy", usernameResolver.resolve(modifierId));
	}
}
