package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.ArticleDomainException;
import cn.tripcrm.cms.server.article.domain.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.PublishedArticleRepository;
import cn.tripcrm.cms.server.common.security.SiteAccessDeniedException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.tag.application.TagAdministration;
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

	private final SiteContextAuthorizer authorizer;
	private final ArticleRepository articles;
	private final ArticleTransitionPersistence persistence;
	private final TagRepository tags;
	private final TagAdministration tagAdministration;
	private final SiteArticlePolicies policies;
	private final ArticleContentPreparer preparer;
	private final ArticleReferenceValidator references;
	private final ArticleSnapshotAssembler snapshots;
	private final PublishedArticleRepository publishedArticles;
	private final Clock clock;

	public ArticleAdministration(SiteContextAuthorizer authorizer, ArticleRepository articles,
			ArticleTransitionPersistence persistence, TagRepository tags,
			TagAdministration tagAdministration, SiteArticlePolicies policies,
			ArticleContentPreparer preparer, ArticleReferenceValidator references,
			ArticleSnapshotAssembler snapshots, PublishedArticleRepository publishedArticles, Clock clock) {
		this.authorizer = authorizer;
		this.articles = articles;
		this.persistence = persistence;
		this.tags = tags;
		this.tagAdministration = tagAdministration;
		this.policies = policies;
		this.preparer = preparer;
		this.references = references;
		this.snapshots = snapshots;
		this.publishedArticles = publishedArticles;
		this.clock = clock;
	}

	/** 新建草稿：只需标题；slug、栏目、标签、封面、SEO 全部可缺省。 */
	@Transactional
	public ArticleSnapshot create(String siteCode, long actorId, ArticleCommand command) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_CREATE);
		PreparedContent prepared = preparer.prepare(site, command);
		references.validate(site, command);
		List<Tag> attached = resolveTags(site, siteCode, actorId, command.tagNames());

		LoadedArticle draft = LoadedArticle.createDraft(site.id(), command.slug(), command.columnId(),
				prepared.content(), actorId, Instant.now(clock));
		LoadedArticle stored = articles.insert(draft.article(), draft.revision());
		tags.replaceArticleTags(site.id(), stored.article().id(), tagIds(attached));
		return snapshots.assemble(site, stored, attached);
	}

	/** 保存一次编辑：只有作者能改自己的草稿；expectedVersion 落后时 409，无自动合并。 */
	@Transactional
	public ArticleSnapshot update(String siteCode, long actorId, long articleId, ArticleCommand command) {
		long expectedVersion = persistence.requireExpectedVersion(command.expectedVersion());
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.ARTICLE_UPDATE);
		LoadedArticle loaded = persistence.requireOwnedArticle(site, articleId, actorId);
		if (loaded.liveFrozen()) {
			publishedArticles.findCurrentByArticleId(site.id(), articleId)
					.orElseThrow(() -> new ArticleDomainException.NotFound(articleId));
			loaded.article().requireSlugMutable(command.slug());
		}
		PreparedContent prepared = preparer.prepare(site, command);
		references.validate(site, command);

		Instant now = Instant.now(clock);
		LoadedArticle.EditOutcome outcome = persistence.guardingConflict(articleId,
				() -> loaded.edit(command.slug(), command.columnId(), prepared.content(), expectedVersion,
						actorId, now));
		LoadedArticle saved = persistence.persistEdit(articleId, outcome, expectedVersion);

		List<Tag> attached;
		if (command.tagNames() == null) {
			attached = tags.findArticleTags(site.id(), articleId);
		} else {
			attached = resolveTags(site, siteCode, actorId, command.tagNames());
			tags.replaceArticleTags(site.id(), articleId, tagIds(attached));
		}
		return snapshots.assemble(site, saved, attached);
	}

	/** 后台详情：作者本人或持有 article:readAny 的成员可读；不是成员 404。 */
	@Transactional(readOnly = true)
	public ArticleSnapshot get(String siteCode, long actorId, long articleId) {
		Site site = authorizer.requireMember(siteCode, actorId);
		LoadedArticle loaded = persistence.requireArticle(site, articleId);
		if (!loaded.ownedBy(actorId) && !authorizer.hasPermission(site, actorId, Permission.ARTICLE_READ_ANY)) {
			throw new SiteAccessDeniedException();
		}
		return snapshots.assemble(site, loaded, tags.findArticleTags(site.id(), articleId));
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
}
