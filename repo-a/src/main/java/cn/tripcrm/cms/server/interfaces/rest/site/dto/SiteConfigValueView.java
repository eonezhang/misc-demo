package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigValue;

import java.util.List;

/** 把封闭的配置值渲染成 JSON：文本、整数、字符串数组；未配置时用该键的空值形状。 */
final class SiteConfigValueView {

	private SiteConfigValueView() {
	}

	static Object render(SiteConfigValue value) {
		return switch (value) {
			case SiteConfigValue.Text text -> text.value();
			case SiteConfigValue.WholeNumber number -> number.value();
			case SiteConfigValue.TextList list -> list.values();
		};
	}

	/** 未配置的键在公开读里表现为 null；集合类键表现为空集合，而不是 null。 */
	static Object absent(SiteConfigKey key) {
		return key.valueKind() == SiteConfigKey.ValueKind.TEXT_LIST ? List.of() : null;
	}
}
