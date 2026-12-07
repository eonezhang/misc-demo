package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import java.util.List;

public record TopicPresentation(String theme, String width) {
	public TopicPresentation {
		theme = "SITE_DEFAULT";
		width = width == null ? "NORMAL" : width;
		if (!List.of("NORMAL", "WIDE").contains(width))
			throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "invalidWidth");
	}
}
