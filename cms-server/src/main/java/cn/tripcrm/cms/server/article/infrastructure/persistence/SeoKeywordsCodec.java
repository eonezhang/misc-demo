package cn.tripcrm.cms.server.article.infrastructure.persistence;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/** SEO 关键词 ↔ JSON 数组文本；空值存 null，读回时是空列表。 */
@Component
class SeoKeywordsCodec {

	private final ObjectMapper json;

	SeoKeywordsCodec(ObjectMapper json) {
		this.json = json;
	}

	String encode(List<String> keywords) {
		if (keywords == null || keywords.isEmpty()) {
			return null;
		}
		try {
			return json.writeValueAsString(keywords);
		} catch (JacksonException failure) {
			throw new IllegalStateException("seo keywords could not be encoded", failure);
		}
	}

	List<String> decode(String raw) {
		if (raw == null || raw.isBlank()) {
			return List.of();
		}
		try {
			JsonNode node = json.readTree(raw);
			if (!node.isArray()) {
				throw new IllegalStateException("stored seo keywords are not an array");
			}
			List<String> keywords = new ArrayList<>();
			for (JsonNode element : node) {
				keywords.add(element.stringValue());
			}
			return List.copyOf(keywords);
		} catch (JacksonException failure) {
			throw new IllegalStateException("stored seo keywords are not valid JSON", failure);
		}
	}
}
