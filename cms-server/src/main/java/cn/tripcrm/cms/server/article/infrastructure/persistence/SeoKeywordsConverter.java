package cn.tripcrm.cms.server.article.infrastructure.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/** JPA 属性转换器：SEO 关键词列表 ↔ JSON 数组文本；空值存 null，读回时为空列表。 */
@Converter
public class SeoKeywordsConverter implements AttributeConverter<List<String>, String> {

	private static final ObjectMapper JSON = new ObjectMapper();

	@Override
	public String convertToDatabaseColumn(List<String> keywords) {
		if (keywords == null || keywords.isEmpty()) {
			return null;
		}
		try {
			return JSON.writeValueAsString(keywords);
		} catch (JacksonException failure) {
			throw new IllegalStateException("seo keywords could not be encoded", failure);
		}
	}

	@Override
	public List<String> convertToEntityAttribute(String raw) {
		if (raw == null || raw.isBlank()) {
			return List.of();
		}
		try {
			JsonNode node = JSON.readTree(raw);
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
