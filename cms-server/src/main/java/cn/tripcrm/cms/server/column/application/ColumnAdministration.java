package cn.tripcrm.cms.server.column.application;

import cn.tripcrm.cms.server.common.cache.ConfigurationCache;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnErrorCode;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.column.domain.ColumnTree;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * 栏目树与公开导航的用例。授权在这里而不是 URL 匹配上：读取要求"是本站成员"（EDITOR 与
 * AUDITOR 只读），写入还要求角色持有 column:manage；不是本站成员统一 404，不泄露站点是否存在。
 */
@Service
public class ColumnAdministration {

	private final SiteContextAuthorizer authorizer;
	private final ColumnRepository columns;
	private final ConfigurationCache cache;
	private final StaffUsernameResolver usernameResolver;
	private final Clock clock;

	public ColumnAdministration(SiteContextAuthorizer authorizer, ColumnRepository columns, ConfigurationCache cache,
			StaffUsernameResolver usernameResolver, Clock clock) {
		this.authorizer = authorizer;
		this.columns = columns;
		this.cache = cache;
		this.usernameResolver = usernameResolver;
		this.clock = clock;
	}

	/**
	 * 唯一性交给库的唯一约束裁定（ADR-0001：仓储层强制隔离）：不做 exists-then-create 预检，
	 * 并发下两个同码请求只有一个能插入，另一个的约束冲突在适配器里翻成 COLUMN_CODE_CONFLICT。
	 * 排序缺省为 0；树只在创建时生长，不支持改挂父栏目。
	 */
	@Transactional
	public Column create(String siteCode, Long actorId, String code, String name, String parentCode,
			Integer sortOrder) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.COLUMN_MANAGE);
		Column parent = parentCode == null ? null
				: columns.findByCode(site.id(), parentCode)
						.orElseThrow(() -> new BusinessException(ColumnErrorCode.COLUMN_NOT_FOUND));
		Column created = columns.insert(Column.create(site.id(), code, name, parent,
				sortOrder == null ? 0 : sortOrder, actorId, Instant.now(clock)));
		cache.invalidate(ConfigurationCache.Region.COLUMN_TREE, site.id());
		return created;
	}

	@Transactional(readOnly = true)
	public ColumnTree treeAsMember(String siteCode, Long actorId) {
		Site site = authorizer.requireMember(siteCode, actorId);
		return ColumnTree.of(columns.findAllBySite(site.id()));
	}

	/** 排序与启停缺省保持现值：更新体可以只带变化字段，身份（id 与层级归属）不可变。 */
	@Transactional
	public Column update(String siteCode, Long actorId, Long columnId, String code, String name,
			Integer sortOrder, Boolean enabled, long expectedVersion) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.COLUMN_MANAGE);
		Column current = requireColumn(site, columnId);
		try {
			Column revised = current.revise(code, name, sortOrder == null ? current.sortOrder() : sortOrder,
					enabled == null ? current.enabled() : enabled, expectedVersion, actorId,
					Instant.now(clock));
			columns.revise(revised, expectedVersion);
			cache.invalidate(ConfigurationCache.Region.COLUMN_TREE, site.id());
			return revised;
		} catch (BusinessException ex) {
			throw enrichIfConflict(ex, columnId);
		}
	}

	/**
	 * 物理删除只对空栏目开放：还有子栏目或文章（含已上线文章）时一律 409，只能停用。
	 * 判断与 DELETE 在同一条语句里完成，并发新增子栏目或文章时删除落败，既不会留下孤儿行，
	 * 也不会把外键冲突漏成 500。
	 */
	@Transactional
	public void delete(String siteCode, Long actorId, Long columnId) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.COLUMN_MANAGE);
		Column column = requireColumn(site, columnId);
		column.ensureNoArticles(columns.hasArticles(site.id(), columnId));
		if (!columns.delete(site.id(), columnId)) {
			column.ensureNoArticles(columns.hasArticles(site.id(), columnId));
			throw new BusinessException(ColumnErrorCode.COLUMN_HAS_CHILDREN);
		}
		cache.invalidate(ConfigurationCache.Region.COLUMN_TREE, site.id());
	}

	/** 公开读：闸门（站点存在且启用）已由公开路径的过滤器完成，这里只投影前台可见的导航树。 */
	@Transactional(readOnly = true)
	public ColumnTree readPublicly(Site site) {
		return cache.read(ConfigurationCache.Region.COLUMN_TREE, site.id(),
				() -> ColumnTree.of(columns.findAllBySite(site.id())).navigation());
	}

	/** 领域只知道账号 id，409 的响应要给人看，所以用户名在这里补上。 */
	private BusinessException enrichIfConflict(BusinessException ex, Long columnId) {
		if (!ex.is(ColumnErrorCode.COLUMN_VERSION_CONFLICT)) {
			return ex;
		}
		Long modifierId = ex.arg("lastModifiedBy") instanceof Long id ? id : null;
		String username = usernameResolver.resolve(modifierId);
		BusinessException translated = ex.withArg("lastModifiedBy", username);
		return translated.arg("columnId") == null ? translated.withArg("columnId", columnId) : translated;
	}

	private Column requireColumn(Site site, Long columnId) {
		return columns.findInSite(site.id(), columnId)
				.orElseThrow(() -> new BusinessException(ColumnErrorCode.COLUMN_NOT_FOUND));
	}
}
