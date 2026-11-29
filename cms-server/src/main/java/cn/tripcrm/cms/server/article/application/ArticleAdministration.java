package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.ArticleBodyRenderer;
import cn.tripcrm.cms.server.article.domain.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.PublishedArticleRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.tag.domain.Tag;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 文章草稿的写路径（工单 08）：授权、加载、落库与挂标签的编排。
 * 渲染净化交给 {@link ArticleContentPreparer}，结构性引用校验交给
 * {@link ArticleReferenceValidator}，标签挂载交给 {@link ArticleTagAttachment}，
 * 读模型交给 {@link ArticleSnapshotAssembler}。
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
	private final ArticleTagAttachment tagAttachment;
	private final ArticleContentPreparer preparer;
	private final ArticleReferenceValidator references;
	private final ArticleSnapshotAssembler snapshots;
	private final PublishedArticleRepository publishedArticles;
	private final ArticleBodyRenderer renderer;
	private final PublicMediaUrls mediaUrls;
	private final Clock clock;

	public ArticleAdministration(SiteContextAuthorizer authorizer, ArticleRepository articles,
			ArticleTransitionPersistence persistence, ArticleTagAttachment tagAttachment,
			ArticleContentPreparer preparer, ArticleReferenceValidator references,
			ArticleSnapshotAssembler snapshots, PublishedArticleRepository publishedArticles,
			ArticleBodyRenderer renderer, PublicMediaUrls mediaUrls, Clock clock) {
		this.renderer = renderer;
		this.mediaUrls = mediaUrls;
		this.authorizer = authorizer;
		this.articles = articles;
		this.persistence = persistence;
		this.tagAttachment = tagAttachment;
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

		LoadedArticle draft = LoadedArticle.createDraft(site.id(), command.slug(), command.columnId(),
				prepared.content(), actorId, Instant.now(clock));
		LoadedArticle stored = articles.insert(draft.article(), draft.revision());
		List<Tag> attached = tagAttachment.attach(site, siteCode, actorId, stored.article().id(),
				command.tagNames());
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
					.orElseThrow(() -> new BusinessException(ArticleErrorCode.ARTICLE_NOT_FOUND));
			loaded.article().requireSlugMutable(command.slug());
		}
		PreparedContent prepared = preparer.prepare(site, command);
		references.validate(site, command);

		Instant now = Instant.now(clock);
		LoadedArticle.EditOutcome outcome = persistence.guardingConflict(articleId,
				() -> loaded.edit(command.slug(), command.columnId(), prepared.content(), expectedVersion,
						actorId, now));
		LoadedArticle saved = persistence.persistEdit(articleId, outcome, expectedVersion);

		List<Tag> attached = tagAttachment.updateOrKeep(site, siteCode, actorId, articleId, command.tagNames());
		return snapshots.assemble(site, saved, attached);
	}

	/** 后台详情：作者本人或持有 article:readAny 的成员可读；不是成员 404。 */
	@Transactional(readOnly = true)
	public ArticleSnapshot get(String siteCode, long actorId, long articleId) {
		Site site = authorizer.requireMember(siteCode, actorId);
		LoadedArticle loaded = persistence.requireArticle(site, articleId);
		if (!loaded.ownedBy(actorId) && !authorizer.hasPermission(site, actorId, Permission.ARTICLE_READ_ANY)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return snapshots.assemble(site, loaded, tagAttachment.findAttached(site, articleId));
	}

	/** 编辑器预览：与写路径同一渲染器，再把 media:// 换成站点可访问地址；不落库。 */
	@Transactional(readOnly = true)
	public String previewBody(String siteCode, long actorId, String bodyMarkdown) {
		Site site = authorizer.requireMember(siteCode, actorId);
		String html = renderer.render(bodyMarkdown == null ? "" : bodyMarkdown).html();
		return mediaUrls.resolveBody(site, html, null).html();
	}
}
