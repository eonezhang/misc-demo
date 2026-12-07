package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSummary;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.topic.application.dto.PublicTopicView;
import cn.tripcrm.cms.server.topic.domain.*;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

/** 冻结文档或预览文档到公开形态的单一出口，只省略确实不可见的引用。 */
@Component
public class PublicTopicRenderer {
	private final PublishedArticleRepository articles;
	private final PublicMediaUrls mediaUrls;
	private final MediaAssetRepository media;
	private final TopicContentPreparer contentPreparer;

	public PublicTopicRenderer(PublishedArticleRepository articles, PublicMediaUrls mediaUrls,
			MediaAssetRepository media, TopicContentPreparer contentPreparer) {
		this.articles = articles;
		this.mediaUrls = mediaUrls;
		this.media = media;
		this.contentPreparer = contentPreparer;
	}

	public PublicTopicView render(Site site, Long id, String slug, Instant publishedAt, TopicContent content) {
		List<Long> articleIds = TopicContentPreparer.articleIds(content);
		Map<Long, PublishedArticleSummary> summaries = articles.findPublishedByIds(site.id(), articleIds).stream()
				.collect(LinkedHashMap::new, (result, article) -> result.put(article.articleId(), article), Map::putAll);
		Set<Long> allMediaIds = new LinkedHashSet<>(contentPreparer.mediaIds(content));
		summaries.values().stream().map(PublishedArticleSummary::coverMediaId).filter(Objects::nonNull)
				.forEach(allMediaIds::add);
		Map<Long, MediaAsset> assets = media.findAllInSite(site.id(), allMediaIds);
		Map<Long, String> urls = mediaUrls.coverUrls(site, allMediaIds);
		Map<Long, String> safeUrls = new HashMap<>(urls);
		List<PublicTopicView.SectionView> sections = content.sections().stream()
				.map(section -> new PublicTopicView.SectionView(section.key(), section.layout(), section.background(),
						renderBlock(section.primary(), site, summaries, safeUrls, assets),
						section.secondary() == null ? null : renderBlock(section.secondary(), site, summaries, safeUrls, assets)))
				.toList();
		String title = content.seo().title() == null ? content.title() : content.seo().title();
		String description = content.seo().description() == null ? content.summary() : content.seo().description();
		return new PublicTopicView(id, slug, content.title(), content.summary(), safeUrls.get(content.coverMediaId()),
				publishedAt, content.presentation(), sections,
				new PublicTopicView.SeoView(title, description, content.seo().keywords(),
						safeUrls.get(content.seo().shareImageMediaId())));
	}

	private PublicTopicView.BlockView renderBlock(ContentBlock block, Site site,
			Map<Long, PublishedArticleSummary> summaries, Map<Long, String> urls, Map<Long, MediaAsset> assets) {
		return switch (block) {
			case null -> null;
			case ContentBlock.Hero b -> new PublicTopicView.Hero(b.key(), "HERO", b.eyebrow(), b.title(),
					b.description(), urls.get(b.imageMediaId()), b.imageAlt(), b.alignment(), links(b.links(), summaries));
			case ContentBlock.RichText b -> new PublicTopicView.RichText(b.key(), "RICH_TEXT", b.heading(),
					mediaUrls.resolveBody(site, b.bodyHtml(), null).html());
			case ContentBlock.Media b -> new PublicTopicView.Media(b.key(), "MEDIA", b.heading(), b.display(),
					b.items().stream().filter(item -> urls.containsKey(item.mediaId()))
							.map(item -> mediaItem(item, urls, summaries, assets)).toList());
			case ContentBlock.ArticleList b -> {
				List<PublicTopicView.ArticleCard> cards = b.articleIds().stream().map(summaries::get)
						.filter(Objects::nonNull).map(article -> articleCard(article, urls)).toList();
				yield cards.isEmpty() ? null : new PublicTopicView.ArticleList(b.key(), "ARTICLE_LIST", b.heading(),
						b.description(), b.layout(), cards);
			}
			case ContentBlock.Promotion b -> new PublicTopicView.Promotion(b.key(), "PROMOTION", b.heading(),
					b.cards().stream().map(card -> promotionCard(card, urls, summaries)).toList());
			case ContentBlock.ActionGroup b -> new PublicTopicView.ActionGroup(b.key(), "ACTION_GROUP", b.heading(),
					b.description(), b.alignment(), links(b.links(), summaries));
		};
	}

	private PublicTopicView.ArticleCard articleCard(PublishedArticleSummary article, Map<Long, String> urls) {
		return new PublicTopicView.ArticleCard(article.slug(), article.title(), article.summary(),
				article.publishedAt(), urls.get(article.coverMediaId()));
	}

	private PublicTopicView.Media.Item mediaItem(ContentBlock.Media.Item item, Map<Long, String> urls,
			Map<Long, PublishedArticleSummary> summaries, Map<Long, MediaAsset> assets) {
		MediaAsset asset = assets.get(item.mediaId());
		return new PublicTopicView.Media.Item(asset == null ? null : asset.type().name(), urls.get(item.mediaId()),
				item.alt(), item.caption(), link(item.link(), summaries));
	}

	private PublicTopicView.PromotionCardView promotionCard(PromotionCard card, Map<Long, String> urls,
			Map<Long, PublishedArticleSummary> summaries) {
		return new PublicTopicView.PromotionCardView(card.title(), card.description(), urls.get(card.mediaId()),
				card.alt(), card.displayPrice(), link(card.link(), summaries));
	}

	private List<PublicTopicView.LinkView> links(List<TopicLink> links, Map<Long, PublishedArticleSummary> summaries) {
		return links.stream().map(link -> link(link, summaries)).filter(Objects::nonNull).toList();
	}

	private PublicTopicView.LinkView link(TopicLink link, Map<Long, PublishedArticleSummary> summaries) {
		if (link == null) return null;
		String target = link.target();
		if ("ARTICLE".equals(link.kind())) {
			PublishedArticleSummary article = summaries.get(link.articleId());
			target = article == null ? null : "/articles/" + article.slug();
		}
		return target == null ? null : new PublicTopicView.LinkView(link.label(), target);
	}
}
