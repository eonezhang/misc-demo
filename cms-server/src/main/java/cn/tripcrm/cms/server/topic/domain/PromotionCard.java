package cn.tripcrm.cms.server.topic.domain;

public record PromotionCard(String title, String description, Long mediaId, String alt,
		String displayPrice, TopicLink link) {
	public PromotionCard {
		title = TopicLink.text(title, 200);
		description = TopicLink.text(description, 1000);
		alt = TopicLink.text(alt, 300);
		displayPrice = TopicLink.text(displayPrice, 100);
	}
}
