package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.application.tag.TagAdministration;
import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleNotFoundException;
import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.ArticleVersionConflictException;
import cn.tripcrm.cms.server.domain.article.InvalidArticleDataException;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.article.Revision;
import cn.tripcrm.cms.server.domain.site.RolePermissionRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteMembership;
import cn.tripcrm.cms.server.domain.site.SiteMembershipRepository;
import cn.tripcrm.cms.server.domain.site.SiteNotFoundException;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import cn.tripcrm.cms.server.domain.tag.Tag;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 文章草稿的写路径（工单 08）：授权、加载、落库与挂标签的编排。
 * 渲染净化交给 {@link ArticleContentPreparer}，结构性引用校验交给
 * {@link ArticleReferenceValidator}，读模型交给 {@link ArticleSnapshotAssembler}。
 *
 * <p>授权在这里而不是 URL 匹配上：写要求 article:create / article:update 且只有作者能改自己的草稿；
 * 读要求 article:readAny（或作者本人）；不是本站成员一律 404。两份状态从创建那一刻就分开：
 * PublicationState 是未上线，Revision 的 ReviewState 是草稿。
 */
@Service
public class ArticleAdministration {

	private final SiteRepository sites;
	private final SiteMembershipRepository memberships;
	private final RolePermissionRepository rolePermissions;
	private final ArticleRepository articles;
	private final TagRepository tags;
	private final TagAdministration tagAdministration;
	private final SiteArticlePolicies policies;
	private final ArticleContentPreparer preparer;
	private final ArticleReferenceValidator references;
	private final ArticleSnapshotAssembler snapshots;
	private final StaffAccountRepository accounts;
	private final Clock clock;

	public ArticleAdministration(SiteRepository sites, SiteMembershipRepository memberships,
			RolePermissionRepository rolePermissions, ArticleRepository articles, TagRepository tags,
			TagAdministration tagAdministration, SiteArticlePolicies policies,
			ArticleContentPreparer preparer, ArticleReferenceValidator references,
			ArticleSnapshotAssembler snapshots, StaffAccountRepository accounts, Clock clock) {
		this.sites = sites;
		this.memberships = memberships;
		this.rolePermissions = rolePermissions;
		this.articles = articles;
		this.tags = tags;
		this.tagAdministration = tagAdministration;
		this.policies = policies;
		this.preparer = preparer;
		this.references = references;
		this.snapshots = snapshots;
		this.accounts = accounts;
		this.clock = clock;
	}

	/** 新建草稿：只需标题；slug、栏目、标签、封面、SEO 全部可缺省。 */
	@Transactional
	public ArticleSnapshot create(String siteCode, long actorId, ArticleCommand command) {
		Site site = requireMember(siteCode, actorId);
		requirePermission(site, actorId, Permission.ARTICLE_CREATE);
		PreparedContent prepared = preparer.prepare(site, command);
		references.validate(site, command);
		List<Tag> attached = resolveTags(site, siteCode, actorId, command.tagNames());

		Instant now = Instant.now(clock);
		Article article = Article.create(site.id(), command.slug(), command.columnId(), actorId, now);
		Revision revision = Revision.create(site.id(), prepared.content(), actorId, now);
		LoadedArticle stored = articles.insert(article, revision);
		tags.replaceArticleTags(site.id(), stored.article().id(), tagIds(attached));
		return snapshots.assemble(site, stored, attached, prepared.warnings());
	}

	/** 保存一次编辑：只有作者能改自己的草稿；expectedVersion 落后时 409，无自动合并。 */
	@Transactional
	public ArticleSnapshot update(String siteCode, long actorId, long articleId, ArticleCommand command) {
		long expectedVersion = requireExpectedVersion(command.expectedVersion());
		Site site = requireMember(siteCode, actorId);
		requirePermission(site, actorId, Permission.ARTICLE_UPDATE);
		LoadedArticle loaded = requireArticle(site, articleId);
		if (!loaded.article().ownedBy(actorId)) {
			throw new ArticleAccessDeniedException();
		}

		PreparedContent prepared = preparer.prepare(site, command);
		references.validate(site, command);

		Instant now = Instant.now(clock);
		// 省略 slug 表示保留现有永久链接；显式空串才表示清除（草稿允许暂时没有 slug）。
		String slug = command.slug() == null ? loaded.article().slug() : command.slug();
		Article revisedArticle;
		Revision revisedRevision;
		try {
			revisedArticle = loaded.article().revise(slug, command.columnId(), expectedVersion, actorId, now);
			revisedRevision = loaded.revision().revise(prepared.content(), expectedVersion, actorId, now);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}

		LoadedArticle saved;
		try {
			saved = articles.revise(revisedArticle, revisedRevision, expectedVersion);
		} catch (ArticleVersionConflictException conflict) {
			throw conflict(articleId, conflict);
		}

		List<Tag> attached;
		if (command.tagNames() == null) {
			attached = tags.findArticleTags(site.id(), articleId);
		} else {
			attached = resolveTags(site, siteCode, actorId, command.tagNames());
			tags.replaceArticleTags(site.id(), articleId, tagIds(attached));
		}
		return snapshots.assemble(site, saved, attached, prepared.warnings());
	}

	/** 后台详情：作者本人或持有 article:readAny 的成员可读；不是成员 404。 */
	@Transactional(readOnly = true)
	public ArticleSnapshot get(String siteCode, long actorId, long articleId) {
		Site site = requireMember(siteCode, actorId);
		LoadedArticle loaded = requireArticle(site, articleId);
		if (!loaded.article().ownedBy(actorId) && !hasPermission(site, actorId, Permission.ARTICLE_READ_ANY)) {
			throw new ArticleAccessDeniedException();
		}
		return snapshots.assemble(site, loaded, tags.findArticleTags(site.id(), articleId), List.of());
	}

	private List<Tag> resolveTags(Site site, String siteCode, long actorId, List<String> tagNames) {
		if (tagNames == null || tagNames.isEmpty()) {
			return List.of();
		}
		List<Tag> resolved = tagAdministration.resolveForAttachment(siteCode, actorId, tagNames);
		int limit = policies.maxTagsPerArticle(site);
		if (resolved.size() > limit) {
			throw new TagLimitExceededException(limit, resolved.size());
		}
		return resolved;
	}

	private List<Long> tagIds(List<Tag> attached) {
		return attached.stream().map(Tag::id).toList();
	}

	private long requireExpectedVersion(Long expectedVersion) {
		if (expectedVersion == null) {
			throw new InvalidArticleDataException("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		return expectedVersion;
	}

	private ArticleConflictException conflict(long articleId, ArticleVersionConflictException conflict) {
		String lastModifiedBy = conflict.lastModifiedBy() == null ? null
				: accounts.findById(conflict.lastModifiedBy()).map(StaffAccount::username).orElse(null);
		return new ArticleConflictException(articleId, conflict.currentVersion(), lastModifiedBy);
	}

	private LoadedArticle requireArticle(Site site, long articleId) {
		return articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new ArticleNotFoundException(articleId));
	}

	private Site requireMember(String siteCode, long actorId) {
		Site site = sites.findByCode(siteCode).orElseThrow(() -> new SiteNotFoundException(siteCode));
		membershipOrNotFound(site, actorId);
		return site;
	}

	private void requirePermission(Site site, long actorId, Permission required) {
		SiteMembership membership = membershipOrNotFound(site, actorId);
		if (!rolePermissions.permissionsOf(membership.role()).contains(required)) {
			throw new ArticleAccessDeniedException();
		}
	}

	private boolean hasPermission(Site site, long actorId, Permission permission) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.map(membership -> rolePermissions.permissionsOf(membership.role()).contains(permission))
				.orElse(false);
	}

	private SiteMembership membershipOrNotFound(Site site, long actorId) {
		return memberships.findBySiteAndStaffAccount(site.id(), actorId)
				.orElseThrow(() -> new SiteNotFoundException(site.siteCode()));
	}
}
