package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;
import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
	@JsonSubTypes.Type(value = ContentBlock.Hero.class, name = "HERO"),
	@JsonSubTypes.Type(value = ContentBlock.RichText.class, name = "RICH_TEXT"),
	@JsonSubTypes.Type(value = ContentBlock.Media.class, name = "MEDIA"),
	@JsonSubTypes.Type(value = ContentBlock.ArticleList.class, name = "ARTICLE_LIST"),
	@JsonSubTypes.Type(value = ContentBlock.Promotion.class, name = "PROMOTION"),
	@JsonSubTypes.Type(value = ContentBlock.ActionGroup.class, name = "ACTION_GROUP") })
public sealed interface ContentBlock {
	String key();
	private static String validKey(String value) {
		try { return UUID.fromString(value).toString(); }
		catch (Exception invalid) { throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "invalidKey"); }
	}
	private static String choice(String value, String fallback, String... allowed) {
		String result = value == null || value.isBlank() ? fallback : value;
		if (!List.of(allowed).contains(result))
			throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "invalidBlockOption");
		return result;
	}
	private static <T> List<T> limit(List<T> items, int maximum) {
		List<T> result = items == null ? List.of() : List.copyOf(items);
		if (result.size() > maximum) throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "tooManyItems");
		return result;
	}
	record Hero(String key, String eyebrow, String title, String description, Long imageMediaId,
			String imageAlt, List<TopicLink> links, String alignment) implements ContentBlock {
		public Hero { key = validKey(key); eyebrow = TopicLink.text(eyebrow, 100); title = TopicLink.text(title, 200);
			description = TopicLink.text(description, 1000); imageAlt = TopicLink.text(imageAlt, 300);
			links = limit(links, 2); alignment = choice(alignment, "LEFT", "LEFT", "CENTER", "RIGHT"); }
	}
	record RichText(String key, String heading, String bodyMarkdown, String bodyHtml) implements ContentBlock {
		public RichText { key = validKey(key); heading = TopicLink.text(heading, 200); bodyMarkdown = bodyMarkdown == null ? "" : bodyMarkdown; }
		public RichText rendered(String html) { return new RichText(key, heading, bodyMarkdown, html); }
	}
	record Media(String key, String heading, List<Item> items, String display) implements ContentBlock {
		public Media { key = validKey(key); heading = TopicLink.text(heading, 200); items = limit(items, 6);
			display = choice(display, "GRID", "SINGLE", "GRID"); }
		public record Item(Long mediaId, String alt, String caption, TopicLink link) {
			public Item { alt = TopicLink.text(alt, 300); caption = TopicLink.text(caption, 500); }
		}
	}
	record ArticleList(String key, String heading, String description, List<Long> articleIds, String layout) implements ContentBlock {
		public ArticleList {
			key = validKey(key); heading = TopicLink.text(heading, 200);
			description = TopicLink.text(description, 1000); articleIds = limit(articleIds, 20);
			layout = choice(layout, "GRID", "LIST", "GRID");
			if (articleIds.stream().distinct().count() != articleIds.size())
				throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "duplicateArticle");
		}
	}
	record Promotion(String key, String heading, List<PromotionCard> cards) implements ContentBlock {
		public Promotion { key = validKey(key); heading = TopicLink.text(heading, 200); cards = limit(cards, 6); }
	}
	record ActionGroup(String key, String heading, String description, List<TopicLink> links, String alignment)
			implements ContentBlock {
		public ActionGroup { key = validKey(key); heading = TopicLink.text(heading, 200);
			description = TopicLink.text(description, 1000); links = limit(links, 3);
			alignment = choice(alignment, "LEFT", "LEFT", "CENTER", "RIGHT"); }
	}
}
