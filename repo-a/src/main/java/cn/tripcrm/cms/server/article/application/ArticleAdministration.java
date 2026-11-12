package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.ArticleDomainException;

import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import cn.tripcrm.cms.server.tag.application.TagAdministration;
import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.PublishedArticleRepository;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.tag.domain.Tag;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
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

	private final ArticleSiteAccess access;
	private final ArticleRepository articles;
	private final TagRepository tags;
	private final TagAdministration tagAdministration;
	private final SiteArticlePolicies policies;
	private final ArticleContentPreparer preparer;
	private final ArticleReferenceValidator references;
	private final ArticleSnapshotAssembler snapshots;
	private final PublishedArticleRepository publishedArticles;
	private final StaffUsernameResolver usernameResolver;
	private final Clock clock;

	public ArticleAdministration(ArticleSiteAccess access, ArticleRepository articles, TagRepository tags,
			TagAdministration tagAdministration, SiteArticlePolicies policies,
			ArticleContentPreparer preparer, ArticleReferenceValidator references,
			ArticleSnapshotAssembler snapshots, StaffUsernameResolver usernameResolver, PublishedArticleRepository publishedArticles, Clock clock) {
		this.access = access;
		this.articles = articles;
		this.tags = tags;
		this.tagAdministration = tagAdministration;
		this.policies = policies;
		this.preparer = preparer;
		this.references = references;
		this.snapshots = snapshots;
		this.usernameResolver = usernameResolver;
		this.publishedArticles = publishedArticles;
		this.clock = clock;
	}

	/** 新建草稿：只需标题；slug、栏目、标签、封面、SEO 全部可缺省。 */
	@Transactional
	public ArticleSnapshot create(String siteCode, long actorId, ArticleCommand command) {
		Site site = access.requirePermission(siteCode, actorId, Permission.ARTICLE_CREATE);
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
		Site site = access.requirePermission(siteCode, actorId, Permission.ARTICLE_UPDATE);
		LoadedArticle loaded = requireArticle(site, articleId);
		if (!loaded.article().ownedBy(actorId)) {
			throw new ArticleAccessDeniedException();
		}
		if (loaded.article().publicationState() == cn.tripcrm.cms.server.article.domain.PublicationState.PUBLISHED
				&& loaded.revision().reviewState() == cn.tripcrm.cms.server.article.domain.ReviewState.APPROVED) {
			publishedArticles.findCurrentByArticleId(site.id(), articleId)
					.orElseThrow(() -> new ArticleDomainException.NotFound(articleId));
			if (command.slug() != null && !command.slug().equals(loaded.article().slug())) {
				throw new ArticleDomainException.InvalidData("slug", "PUBLISHED_ARTICLE_SLUG_IMMUTABLE");
			}
			PreparedContent prepared = preparer.prepare(site, command);
			references.validate(site, command);
			Instant now = Instant.now(clock);
			Article revisedArticle = loaded.article().revise(loaded.article().slug(), command.columnId(), expectedVersion,
					actorId, now);
			// 新 Revision 直接沿用 Article 推进后的版本，避免两份版本号各自计算后脱钩。
			Revision draft = Revision.startFromPublished(site.id(), articleId, prepared.content(), actorId, now,
					revisedArticle.version());
			LoadedArticle saved = articles.insertRevision(revisedArticle, draft, expectedVersion);
			List<Tag> attached = command.tagNames() == null ? tags.findArticleTags(site.id(), articleId)
					: resolveTags(site, siteCode, actorId, command.tagNames());
			if (command.tagNames() != null) {
				tags.replaceArticleTags(site.id(), articleId, tagIds(attached));
			}
			return snapshots.assemble(site, saved, attached, prepared.warnings());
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
			revisedRevision = loaded.article().beginEditing(loaded.revision(), prepared.content(),
					expectedVersion, actorId, now);
		} catch (ArticleDomainException.VersionConflict conflict) {
			throw conflict(articleId, conflict);
		}

		LoadedArticle saved;
		try {
			saved = articles.revise(revisedArticle, revisedRevision, expectedVersion);
		} catch (ArticleDomainException.VersionConflict conflict) {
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
		Site site = access.requireMember(siteCode, actorId);
		LoadedArticle loaded = requireArticle(site, articleId);
		if (!loaded.article().ownedBy(actorId) && !access.hasPermission(site, actorId, Permission.ARTICLE_READ_ANY)) {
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
			throw new ArticleDomainException.InvalidData("expectedVersion", "EXPECTED_VERSION_REQUIRED");
		}
		return expectedVersion;
	}

	private ArticleConflictException conflict(long articleId, ArticleDomainException.VersionConflict conflict) {
		return new ArticleConflictException(articleId, conflict.currentVersion(),
				usernameResolver.resolve(conflict.lastModifiedBy()));
	}

	private LoadedArticle requireArticle(Site site, long articleId) {
		return articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new ArticleDomainException.NotFound(articleId));
	}

}
