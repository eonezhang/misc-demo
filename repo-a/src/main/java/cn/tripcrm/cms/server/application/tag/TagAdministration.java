package cn.tripcrm.cms.server.application.tag;

import cn.tripcrm.cms.server.domain.site.RolePermissionRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.application.site.SiteConfiguration;
import cn.tripcrm.cms.server.domain.site.SiteConfigValue;
import cn.tripcrm.cms.server.domain.site.SiteMembership;
import cn.tripcrm.cms.server.domain.site.SiteMembershipRepository;
import cn.tripcrm.cms.server.domain.site.SiteNotFoundException;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import cn.tripcrm.cms.server.domain.tag.InvalidTagDataException;
import cn.tripcrm.cms.server.domain.tag.Tag;
import cn.tripcrm.cms.server.domain.tag.TagDeactivatedException;
import cn.tripcrm.cms.server.domain.tag.TagHasReferencesException;
import cn.tripcrm.cms.server.domain.tag.TagNotFoundException;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import cn.tripcrm.cms.server.domain.tag.TagVersionConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 标签词表的用例（工单 06）。授权在这里而不是 URL 匹配上：读要求"是本站成员"，
 * 创造（挂标签时）要求 tag:attach，改名/合并/停用/删除各自要求对应 Permission；
 * 不是本站成员一律 404，不泄露站点是否存在。
 *
 * <p>名字只存在标签实体一处、引用按 tag id 存放，因此改名对所有引用即时可见；
 * 合并把源的全部引用转到目标并停用源；有引用的标签禁止物理删除，只能停用。
 */
@Service
public class TagAdministration {

	// 承接 ADR-0008：默认值是消费方的有效值语义，不在建站时物化。
	private static final int DEFAULT_MAX_TAGS_PER_ARTICLE = 10;

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final RolePermissionRepository rolePermissions;
	private final TagRepository tags;
	private final SiteConfiguration configs;
	private final TagCatalog catalog;
	private final StaffAccountRepository accounts;
	private final Clock clock;

	public TagAdministration(SiteRepository sites, SiteMembershipRepository memberships,
			RolePermissionRepository rolePermissions, TagRepository tags, SiteConfiguration configs,
			TagCatalog catalog, StaffAccountRepository accounts, Clock clock) {
		this.sites = sites;
		this.memberships = memberships;
		this.rolePermissions = rolePermissions;
		this.tags = tags;
		this.configs = configs;
		this.catalog = catalog;
		this.accounts = accounts;
		this.clock = clock;
	}

	/**
	 * 开放词表：按归一化名称解析，已存在（含仅大小写/空白差异）就复用，否则原子地新建。
	 * 停用标签的名字仍被占用——它既不会被复活、也不会新建第二个，而是直接拒绝被新引用选中。
	 */
	@Transactional
	public TagCreationResult resolveOrCreate(String siteCode, Long actorId, String name) {
		Site site = requireTagManager(siteCode, actorId, Permission.TAG_ATTACH);
		Resolved resolved = resolve(site, actorId, name);
		return new TagCreationResult(snapshot(resolved.tag()), resolved.created());
	}

	/**
	 * 文章写路径挂标签时用：按归一化名称逐个复用或新建，同一请求里的重复名称只算一个；
	 * 停用标签的名字仍被占用，不会被复活，也不能被新引用选中。
	 */
	@Transactional
	public List<Tag> resolveForAttachment(String siteCode, Long actorId, List<String> names) {
		Site site = requireTagManager(siteCode, actorId, Permission.TAG_ATTACH);
		Map<String, Tag> resolved = new java.util.LinkedHashMap<>();
		for (String name : names) {
			Tag tag = resolve(site, actorId, name).tag();
			resolved.putIfAbsent(Tag.normalized(name), tag);
		}
		return List.copyOf(resolved.values());
	}

	private Resolved resolve(Site site, Long actorId, String name) {
		String normalized = Tag.normalized(name);
		Optional<Tag> existing = tags.findByNormalizedName(site.id(), normalized);
		if (existing.isPresent()) {
			return new Resolved(requireSelectable(existing.get()), false);
		}
		int inserted = tags.insertIfAbsent(Tag.create(site.id(), name, actorId, Instant.now(clock)));
		catalog.invalidate(site.id());
		Tag resolved = tags.findByNormalizedName(site.id(), normalized).orElseThrow();
		return new Resolved(requireSelectable(resolved), inserted == 1);
	}

	private record Resolved(Tag tag, boolean created) {
	}

	/** 词表读模型：含停用标签与每项引用数，以及本站每篇标签数上限的有效值。 */
	@Transactional(readOnly = true)
	public TagVocabulary vocabulary(String siteCode, Long actorId) {
		Site site = requireMembership(siteCode, actorId);
		Map<Long, Integer> counts = tags.referenceCounts(site.id());
		List<TagSnapshot> items = tags.findAllBySite(site.id()).stream()
				.map(tag -> new TagSnapshot(tag, counts.getOrDefault(tag.id(), 0)))
				.toList();
		// 5–10 的合法性由 SiteConfigKey 在写入时校验；未配置时消费方回落到默认 10。
		int maxTagsPerArticle = configs.find(site.id(), SiteConfigKey.MAX_TAGS_PER_ARTICLE)
				.map(item -> ((SiteConfigValue.WholeNumber) item.value()).value())
				.orElse(DEFAULT_MAX_TAGS_PER_ARTICLE);
		return new TagVocabulary(items, maxTagsPerArticle);
	}

	/** 改名：身份与引用都不变，名字与归一化结果更新，版本 +1；撞既有归一化名回 409。 */
	@Transactional
	public TagSnapshot rename(String siteCode, Long actorId, Long tagId, String name, long expectedVersion) {
		Site site = requireTagManager(siteCode, actorId, Permission.TAG_RENAME);
		Tag current = requireTag(site, tagId);
		try {
			Tag renamed = current.rename(name, expectedVersion, actorId, Instant.now(clock));
			tags.revise(renamed, expectedVersion);
			catalog.invalidate(site.id());
			return snapshot(renamed);
		} catch (TagVersionConflictException conflict) {
			throw enrich(conflict, tagId);
		}
	}

	/**
	 * 合并：把 source 的全部引用转到 target（去重）并停用 source；expectedVersion 守卫 source。
	 * 不能合并进自己（会把全部引用删空），也不能合并进停用标签（会绕过"停用不可再被引用"）。
	 */
	@Transactional
	public TagSnapshot merge(String siteCode, Long actorId, Long sourceTagId, Long targetTagId,
			long expectedVersion) {
		Site site = requireTagManager(siteCode, actorId, Permission.TAG_MERGE);
		Tag source = requireTag(site, sourceTagId);
		Tag target = requireTag(site, targetTagId);
		if (source.id().equals(target.id())) {
			throw new InvalidTagDataException("targetTagId", "SAME_TAG");
		}
		if (!target.enabled()) {
			throw new TagDeactivatedException(target.name());
		}
		try {
			Tag deactivated = source.disable(expectedVersion, actorId, Instant.now(clock));
			tags.transferReferences(site.id(), sourceTagId, targetTagId);
			tags.revise(deactivated, expectedVersion);
			catalog.invalidate(site.id());
			return snapshot(deactivated);
		} catch (TagVersionConflictException conflict) {
			throw enrich(conflict, sourceTagId);
		}
	}

	/** 停用：只翻转 enabled，名字仍被占用，因而不再可被新引用选中；已有引用原样保留。 */
	@Transactional
	public TagSnapshot deactivate(String siteCode, Long actorId, Long tagId, long expectedVersion) {
		Site site = requireTagManager(siteCode, actorId, Permission.TAG_DEACTIVATE);
		Tag current = requireTag(site, tagId);
		try {
			Tag disabled = current.disable(expectedVersion, actorId, Instant.now(clock));
			tags.revise(disabled, expectedVersion);
			catalog.invalidate(site.id());
			return snapshot(disabled);
		} catch (TagVersionConflictException conflict) {
			throw enrich(conflict, tagId);
		}
	}

	/** 物理删除：仍有引用禁止删除、只能停用；"无引用"由单条 DELETE 裁定，兜住并发新增引用。 */
	@Transactional
	public void delete(String siteCode, Long actorId, Long tagId) {
		Site site = requireTagManager(siteCode, actorId, Permission.TAG_DELETE);
		requireTag(site, tagId);
		if (tags.referenceCount(site.id(), tagId) > 0) {
			throw new TagHasReferencesException(tagId);
		}
		if (!tags.deleteIfUnreferenced(site.id(), tagId)) {
			// 并发：检查与删除之间有人新增引用，或标签已被并发删除。
			if (tags.referenceCount(site.id(), tagId) > 0) {
				throw new TagHasReferencesException(tagId);
			}
			throw new TagNotFoundException(tagId);
		}
		catalog.invalidate(site.id());
	}

	private Tag requireSelectable(Tag tag) {
		if (!tag.enabled()) {
			throw new TagDeactivatedException(tag.name());
		}
		return tag;
	}

	private TagSnapshot snapshot(Tag tag) {
		return new TagSnapshot(tag, (int) tags.referenceCount(tag.siteId(), tag.id()));
	}

	/** 领域只知道账号 id，409 的响应要给人看，所以用户名在这里补上。 */
	private TagConflictException enrich(TagVersionConflictException conflict, Long tagId) {
		String lastModifiedBy = conflict.lastModifiedBy() == null ? null
				: accounts.findById(conflict.lastModifiedBy()).map(StaffAccount::username).orElse(null);
		return new TagConflictException(tagId, conflict.currentVersion(), lastModifiedBy);
	}

	private Tag requireTag(Site site, Long tagId) {
		return tags.findInSite(site.id(), tagId).orElseThrow(() -> new TagNotFoundException(tagId));
	}

	private Site requireMembership(String siteCode, Long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		membershipOrNotFound(site, actorId);
		return site;
	}

	private Site requireTagManager(String siteCode, Long actorId, Permission required) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		SiteMembership membership = membershipOrNotFound(site, actorId);
		// 角色的权力来自库里的映射，不来自角色名：编辑映射后立刻生效（工单 04）。
		if (!rolePermissions.permissionsOf(membership.role()).contains(required)) {
			throw new TagAccessDeniedException();
		}
		return site;
	}

	/** 不是本站成员与站点不存在一样处理：都是 404，不泄露"这个站点有别人"。 */
	private SiteMembership membershipOrNotFound(Site site, Long actorId) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new SiteNotFoundException(site.siteCode()));
	}
}
