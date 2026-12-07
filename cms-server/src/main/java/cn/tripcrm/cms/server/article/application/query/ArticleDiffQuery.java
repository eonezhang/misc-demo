package cn.tripcrm.cms.server.article.application.query;

import cn.tripcrm.cms.server.article.application.dto.ArticleDiffView;
import cn.tripcrm.cms.server.article.application.write.SiteArticleSettings;
import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.article.domain.ArticleRevisionDiff;
import cn.tripcrm.cms.server.article.domain.value.EffectiveSeo;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.value.PublicationState;
import cn.tripcrm.cms.server.article.domain.PublishedArticle;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.article.domain.PublishedVersion;
import cn.tripcrm.cms.server.article.domain.value.PublishedVersionSnapshot;
import cn.tripcrm.cms.server.article.domain.Revision;
import cn.tripcrm.cms.server.article.domain.value.SeoMetadata;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 后台结构化差异（工单 16）：比较当前 PublishedVersion 与活动 Revision，
 * 把领域算出的字段/标签/正文差异补上栏目名、封面地址与用户名等展示信息。
 *
 * <p>授权与文章详情一致：作者、持 article:readAny 的本站成员、或能看审核队列的审核人可读；
 * 不是本站成员一律 404。DRAFT / REJECTED / IN_REVIEW / 已批准待预约的 Revision 都能看差异，
 * 没有活动 Revision 时 409。跨站点与目标不存在不会泄露文章是否存在。
 */
@Service
public class ArticleDiffQuery {

	private final SiteContextAuthorizer authorizer;
	private final ArticleRepository articles;
	private final PublishedArticleRepository publishedArticles;
	private final TagRepository tags;
	private final ColumnRepository columns;
	private final PublicMediaUrls mediaUrls;
	private final StaffUsernameResolver usernames;
	private final SiteArticleSettings settings;

	public ArticleDiffQuery(SiteContextAuthorizer authorizer, ArticleRepository articles,
			PublishedArticleRepository publishedArticles, TagRepository tags, ColumnRepository columns,
			PublicMediaUrls mediaUrls, StaffUsernameResolver usernames, SiteArticleSettings settings) {
		this.authorizer = authorizer;
		this.articles = articles;
		this.publishedArticles = publishedArticles;
		this.tags = tags;
		this.columns = columns;
		this.mediaUrls = mediaUrls;
		this.usernames = usernames;
		this.settings = settings;
	}

	@Transactional(readOnly = true)
	public ArticleDiffView diff(String siteCode, long actorId, long articleId) {
		Site site = authorizer.requireMember(siteCode, actorId);
		LoadedArticle loaded = articles.findInSite(site.id(), articleId)
				.orElseThrow(() -> new BusinessException(ArticleErrorCode.ARTICLE_NOT_FOUND));
		Article article = loaded.article();
		Revision revision = loaded.revision();
		requireReader(site, article, actorId);
		// 已经生效的 APPROVED Revision 是历史快照，不是活动编辑版本；预约待生效的 APPROVED 仍可比较。
		if (!loaded.hasActiveRevision()) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_DIFF_NOT_AVAILABLE);
		}

		Optional<PublishedArticle> published = publishedArticles.findCurrentByArticleId(site.id(), articleId);
		Optional<PublishedVersionSnapshot> snapshot = publishedArticles.findCurrentSnapshot(site.id(), articleId);
		String publicationType = publicationType(article, published.isPresent());
		ArticleDiffView.ContentVersion baseline = published
				.map(current -> baselineView(site, article, current.version(), snapshot.orElse(null)))
				.orElse(null);
		ArticleDiffView.ContentVersion pending = revisionView(site, article, revision, publicationType);

		ArticleRevisionDiff diff = ArticleRevisionDiff.compare(
				baseline == null ? null : new ArticleRevisionDiff.Side(article.slug(), baseline.columnId(),
						tagRefs(baseline.tags()), published.get().version().content()),
				new ArticleRevisionDiff.Side(article.slug(), pending.columnId(), tagRefs(pending.tags()),
						revision.content()));
		Long publishedVersion = published.isPresent()
				? snapshot.map(PublishedVersionSnapshot::sourceRevisionVersion).orElse(null)
				: null;
		return new ArticleDiffView(articleId, publicationType, baseline, pending, publishedVersion,
				revision.version(), diff);
	}

	private void requireReader(Site site, Article article, long actorId) {
		if (article.ownedBy(actorId)
				|| authorizer.hasPermission(site, actorId, Permission.ARTICLE_READ_ANY)
				|| authorizer.hasPermission(site, actorId, Permission.ARTICLE_APPROVE)
				|| authorizer.hasPermission(site, actorId, Permission.ARTICLE_REJECT)) {
			return;
		}
		throw new BusinessException(CommonErrorCode.FORBIDDEN);
	}

	private String publicationType(Article article, boolean hasBaseline) {
		if (!hasBaseline) {
			return "INITIAL_PUBLICATION";
		}
		return article.publicationState() == PublicationState.WITHDRAWN
				? "REPUBLISH" : "CONTENT_UPDATE";
	}

	private ArticleDiffView.ContentVersion baselineView(Site site, Article article, PublishedVersion version,
			PublishedVersionSnapshot snapshot) {
		ArticleContent content = version.content();
		Long columnId = snapshot != null && snapshot.columnId() != null
				? snapshot.columnId() : article.columnId();
		List<ArticleDiffView.TagView> baselineTags = snapshot == null ? List.of()
				: snapshot.tagIds().stream()
						.flatMap(tagId -> tags.findInSite(site.id(), tagId).stream())
						.map(tag -> new ArticleDiffView.TagView(tag.id(), tag.name()))
						.toList();
		long versionNumber = snapshot == null ? 0 : snapshot.sourceRevisionVersion();
		return new ArticleDiffView.ContentVersion(version.id(), versionNumber, content.title(), article.slug(),
				content.summary(), content.bodyMarkdown(), content.bodyHtml(), columnId,
				columnName(site, columnId), baselineTags, content.coverMediaId(),
				mediaUrls.coverUrl(site, content.coverMediaId()), content.accessPolicy().name(),
				seoView(site, content), article.authorId(), usernames.resolve(article.authorId()), null,
				version.publishedAt(), null, null, null, null, null, null, version.publishedAt());
	}

	private ArticleDiffView.ContentVersion revisionView(Site site, Article article, Revision revision,
			String publicationType) {
		ArticleContent content = revision.content();
		List<ArticleDiffView.TagView> currentTags = tags.findArticleTags(site.id(), article.id()).stream()
				.map(tag -> new ArticleDiffView.TagView(tag.id(), tag.name()))
				.toList();
		String lastModifiedBy = usernames.resolve(revision.updatedBy());
		return new ArticleDiffView.ContentVersion(revision.id(), revision.version(), content.title(),
				article.slug(), content.summary(), content.bodyMarkdown(), content.bodyHtml(),
				article.columnId(), columnName(site, article.columnId()), currentTags,
				content.coverMediaId(), mediaUrls.coverUrl(site, content.coverMediaId()),
				content.accessPolicy().name(), seoView(site, content), article.authorId(),
				usernames.resolve(article.authorId()), lastModifiedBy, revision.updatedAt(), revision.id(),
				revision.reviewState().name(), revision.publishAt(), revision.publishAt(), publicationType,
				lastModifiedBy, null);
	}

	private String columnName(Site site, Long columnId) {
		return columnId == null ? null
				: columns.findInSite(site.id(), columnId).map(Column::name).orElse(null);
	}

	private ArticleDiffView.SeoView seoView(Site site, ArticleContent content) {
		SeoMetadata seo = content.seo();
		EffectiveSeo effective = seo.effective(content.title(), settings.siteName(site), content.summary());
		return new ArticleDiffView.SeoView(seo.title(), seo.description(), seo.keywords(),
				seo.shareImageMediaId(), effective.title(), effective.description());
	}

	private List<ArticleRevisionDiff.TagRef> tagRefs(List<ArticleDiffView.TagView> views) {
		return views.stream().map(tag -> new ArticleRevisionDiff.TagRef(tag.id(), tag.name())).toList();
	}
}
