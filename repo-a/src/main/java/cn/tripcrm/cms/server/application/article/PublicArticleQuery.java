package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.ArticleDomainException;

import cn.tripcrm.cms.server.application.media.PublicMediaUrls;
import cn.tripcrm.cms.server.application.site.SiteContext;
import cn.tripcrm.cms.server.domain.article.AccessPolicy;
import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleContent;
import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.EffectiveSeo;
import cn.tripcrm.cms.server.domain.article.PublishedArticle;
import cn.tripcrm.cms.server.domain.article.PublishedArticleRepository;
import cn.tripcrm.cms.server.domain.article.PublishedVersion;
import cn.tripcrm.cms.server.domain.article.SeoMetadata;
import cn.tripcrm.cms.server.domain.article.SubscriptionPolicy;
import cn.tripcrm.cms.server.domain.column.Column;
import cn.tripcrm.cms.server.domain.column.ColumnRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.tag.Tag;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 站点前台的文章详情（工单 10）。只读已上线且当前生效的版本，按 slug 定位——不含栏目，
 * 因此换栏目不改变链接；站点闸门与"未上线/已撤回/已软删一律 404"都由线上状态与公开过滤器裁定。
 *
 * <p>遮蔽后置：SUBSCRIBED 内容对无订阅权利者连正文字段都不产生；只有成功返回正文才累计阅读数，
 * 被遮蔽的访问与后台送审详情的读取都不计数（spec §可见性与订阅）。
 */
@Service
public class PublicArticleQuery {

	private final PublishedArticleRepository publishedArticles;
	private final ArticleRepository articles;
	private final TagRepository tags;
	private final ColumnRepository columns;
	private final SiteArticlePolicies policies;
	private final PublicMediaUrls mediaUrls;
	private final SubscriptionPolicy subscriptions;

	public PublicArticleQuery(PublishedArticleRepository publishedArticles, ArticleRepository articles,
			TagRepository tags, ColumnRepository columns, SiteArticlePolicies policies,
			PublicMediaUrls mediaUrls, SubscriptionPolicy subscriptions) {
		this.publishedArticles = publishedArticles;
		this.articles = articles;
		this.tags = tags;
		this.columns = columns;
		this.policies = policies;
		this.mediaUrls = mediaUrls;
		this.subscriptions = subscriptions;
	}

	@Transactional
	public PublicArticleView detail(String slug) {
		Site site = SiteContext.currentSite();
		PublishedArticle published = publishedArticles.findCurrentBySlug(site.id(), slug)
				.orElseThrow(() -> new ArticleDomainException.NotFound(slug));
		Article article = published.article();
		PublishedVersion version = published.version();
		ArticleContent content = version.content();

		boolean bodyReadable = content.accessPolicy() == AccessPolicy.FREE
				|| subscriptions.grantsSubscribedBody(site.id(), article.id());
		String bodyHtml = null;
		String bodyMarkdown = null;
		long views = article.viewCount();
		if (bodyReadable) {
			PublicMediaUrls.ResolvedBody body = mediaUrls.resolveBody(site, content.bodyHtml(),
					content.bodyMarkdown());
			bodyHtml = body.html();
			bodyMarkdown = body.markdown();
			views = articles.recordView(site.id(), article.id());
		}

		SeoMetadata seo = content.seo();
		EffectiveSeo effective = seo.effective(content.title(), policies.siteName(site), content.summary());
		Optional<Column> column = columnOf(site, article);
		// Preview 恒等于 Summary：没有按比例截断，也没有"更多"分隔符（spec §可见性与订阅）。
		String preview = content.summary();
		return new PublicArticleView(article.slug(), content.title(), content.summary(), preview,
				bodyMarkdown, bodyHtml, column.map(Column::code).orElse(null),
				column.map(Column::name).orElse(null), tagViews(site, article.id()),
				version.publishedAt(), views, content.accessPolicy().name(),
				mediaUrls.coverUrl(site, content.coverMediaId()),
				new PublicArticleView.SeoView(seo.title(), seo.description(), seo.keywords(),
						mediaUrls.coverUrl(site, seo.shareImageMediaId()), effective.title(),
						effective.description()));
	}

	private List<PublicArticleView.TagView> tagViews(Site site, Long articleId) {
		return tags.findArticleTags(site.id(), articleId).stream()
				.map(tag -> new PublicArticleView.TagView(tag.id(), tag.name()))
				.toList();
	}

	/** 停用的栏目只影响导航与栏目聚合页：文章详情照常可读（工单 05 不变式）。 */
	private Optional<Column> columnOf(Site site, Article article) {
		return article.columnId() == null ? Optional.empty()
				: columns.findInSite(site.id(), article.columnId());
	}
}
