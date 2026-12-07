package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import java.util.List;

public record TopicSeoMetadata(String title, String description, List<String> keywords, Long shareImageMediaId) {
	public TopicSeoMetadata {
		title = title == null || title.isBlank() ? null : title.strip();
		description = description == null || description.isBlank() ? null : description.strip();
		keywords = keywords == null ? List.of() : List.copyOf(keywords);
		if ((title != null && title.length() > 70) || (description != null && description.length() > 170)
				|| keywords.size() > 10) throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "seoLimits");
	}
}
