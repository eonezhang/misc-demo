package cn.tripcrm.cms.server.interfaces.rest.site;

import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigProblem;
import cn.tripcrm.cms.server.domain.site.SiteConfigValue;
import cn.tripcrm.cms.server.domain.site.SiteDomainException;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/** HTTP 的 JSON 值到领域配置值：JSON 类型与键不符在这里就拒绝，而不是落到库里再被读错。 */
final class SiteConfigRequestMapper {

	private SiteConfigRequestMapper() {
	}

	static SiteConfigValue toValue(SiteConfigKey key, JsonNode value) {
		if (value == null || value.isNull() || value.isMissingNode()) {
			throw new SiteDomainException.InvalidConfigValue(key, SiteConfigProblem.VALUE_REQUIRED);
		}
		return switch (key.valueKind()) {
			case TEXT -> {
				if (!value.isString()) {
					throw mismatch(key);
				}
				yield SiteConfigValue.text(value.stringValue());
			}
			case WHOLE_NUMBER -> {
				if (!value.isIntegralNumber() || !value.canConvertToInt()) {
					throw mismatch(key);
				}
				yield SiteConfigValue.wholeNumber(value.intValue());
			}
			case TEXT_LIST -> SiteConfigValue.textList(textList(key, value));
		};
	}

	private static List<String> textList(SiteConfigKey key, JsonNode value) {
		if (!value.isArray()) {
			throw mismatch(key);
		}
		List<String> values = new ArrayList<>();
		for (JsonNode element : value) {
			if (!element.isString()) {
				throw mismatch(key);
			}
			values.add(element.stringValue());
		}
		return values;
	}

	private static SiteDomainException.InvalidConfigValue mismatch(SiteConfigKey key) {
		return new SiteDomainException.InvalidConfigValue(key, SiteConfigProblem.VALUE_TYPE_MISMATCH);
	}
}
