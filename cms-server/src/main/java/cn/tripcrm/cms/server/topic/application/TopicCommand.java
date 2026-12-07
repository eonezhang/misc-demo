package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.topic.domain.*;
import java.time.Instant;
import java.util.List;

public record TopicCommand(Long expectedVersion, String title, String slug, String summary, Long coverMediaId,
		TopicPresentation presentation, List<Section> sections, TopicSeoMetadata seo) {
	public TopicContent content() { return new TopicContent(title,slug,summary,coverMediaId,presentation,sections,seo); }
}
