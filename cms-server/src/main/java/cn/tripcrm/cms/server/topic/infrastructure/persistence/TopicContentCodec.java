package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import cn.tripcrm.cms.server.topic.domain.TopicContent;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class TopicContentCodec {
	private final ObjectMapper json;

	public TopicContentCodec(ObjectMapper json) {
		this.json = json;
	}

	public String write(TopicContent content) {
		try {
			return json.writeValueAsString(content);
		} catch (RuntimeException failure) {
			throw new IllegalArgumentException("Cannot serialize topic", failure);
		}
	}

	public TopicContent read(String content) {
		try {
			return json.readValue(content, TopicContent.class);
		} catch (RuntimeException failure) {
			throw new IllegalArgumentException("Cannot deserialize topic", failure);
		}
	}
}
