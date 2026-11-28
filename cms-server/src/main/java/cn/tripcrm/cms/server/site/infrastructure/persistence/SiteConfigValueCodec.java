package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/**
 * 配置值 ↔ JSON 文本。类型由键的 ValueKind 决定，而不是靠读 JSON 猜：
 * 同一段 \"10\" 对文本键是字符串、对整数键根本不合法。
 */
@Component
public class SiteConfigValueCodec {

	private final ObjectMapper json;

	SiteConfigValueCodec(ObjectMapper json) {
		this.json = json;
	}

	public String encode(SiteConfigValue value) {
		Object payload = switch (value) {
			case SiteConfigValue.Text text -> text.value();
			case SiteConfigValue.WholeNumber number -> number.value();
			case SiteConfigValue.TextList list -> list.values();
		};
		try {
			return json.writeValueAsString(payload);
		} catch (JacksonException failure) {
			throw new IllegalStateException("a site config value could not be encoded", failure);
		}
	}

	public SiteConfigValue decode(String raw, SiteConfigKey key) {
		try {
			JsonNode node = json.readTree(raw);
			return switch (key.valueKind()) {
				case TEXT -> SiteConfigValue.text(node.stringValue());
				case WHOLE_NUMBER -> SiteConfigValue.wholeNumber(node.intValue());
				case TEXT_LIST -> SiteConfigValue.textList(textList(node));
			};
		} catch (JacksonException failure) {
			throw new IllegalStateException("a stored site config value is not valid JSON", failure);
		}
	}

	private static List<String> textList(JsonNode node) {
		if (!node.isArray()) {
			throw new IllegalStateException("a stored text-list site config value is not an array");
		}
		List<String> values = new ArrayList<>();
		for (JsonNode element : node) {
			if (!element.isString()) {
				throw new IllegalStateException("a stored text-list site config element is not a string");
			}
			values.add(element.stringValue());
		}
		return values;
	}
}
