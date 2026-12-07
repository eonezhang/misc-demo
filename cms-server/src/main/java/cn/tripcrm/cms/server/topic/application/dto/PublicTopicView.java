package cn.tripcrm.cms.server.topic.application.dto;

import cn.tripcrm.cms.server.topic.domain.TopicPresentation;

import java.time.Instant;
import java.util.List;

/** 读者与 Staff 预览共用的专题公开形态；不含 Markdown、审核或编辑字段。 */
public record PublicTopicView(Long id, String slug, String title, String summary, String coverMediaUrl,
		Instant publishedAt, TopicPresentation presentation, List<SectionView> sections, SeoView seo) {
	public record SectionView(String key, String layout, String background, BlockView primary,
			BlockView secondary) {}
	public sealed interface BlockView permits Hero, RichText, Media, ArticleList, Promotion, ActionGroup {
		String key();
		String type();
	}
	public record LinkView(String label, String target) {}
	public record ArticleCard(String slug, String title, String summary, Instant publishedAt, String coverMediaUrl) {}
	public record Hero(String key, String type, String eyebrow, String title, String description,
			String imageUrl, String imageAlt, String alignment, List<LinkView> links) implements BlockView {}
	public record RichText(String key, String type, String heading, String bodyHtml) implements BlockView {}
	public record Media(String key, String type, String heading, String display, List<Item> items) implements BlockView {
		public record Item(String kind, String url, String alt, String caption, LinkView link) {}
	}
	public record ArticleList(String key, String type, String heading, String description, String layout,
			List<ArticleCard> articles) implements BlockView {}
	public record Promotion(String key, String type, String heading, List<PromotionCardView> cards) implements BlockView {}
	public record PromotionCardView(String title, String description, String imageUrl, String alt,
			String displayPrice, LinkView link) {}
	public record ActionGroup(String key, String type, String heading, String description, String alignment,
			List<LinkView> links) implements BlockView {}
	public record SeoView(String effectiveTitle, String effectiveDescription, List<String> keywords,
			String shareImageUrl) {}
	public record Summary(Long id, String slug, String title, String summary, String coverMediaUrl,
			Instant publishedAt) {}
}
