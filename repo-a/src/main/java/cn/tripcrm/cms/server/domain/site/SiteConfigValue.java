package cn.tripcrm.cms.server.domain.site;

import java.util.List;
import java.util.Objects;

/**
 * 站点配置值的封闭类型：文本、整数、文本集合三种，与 {@link SiteConfigKey.ValueKind} 一一对应。
 * 用类型而不是裸字符串承载值，"标签上限可以写成 10 个字符的文本"这类错误在进入存储前就被挡住。
 */
public sealed interface SiteConfigValue
		permits SiteConfigValue.Text, SiteConfigValue.WholeNumber, SiteConfigValue.TextList {

	static Text text(String value) {
		return new Text(value);
	}

	static WholeNumber wholeNumber(int value) {
		return new WholeNumber(value);
	}

	static TextList textList(List<String> values) {
		return new TextList(values);
	}

	record Text(String value) implements SiteConfigValue {

		public Text {
			Objects.requireNonNull(value, "value");
		}
	}

	record WholeNumber(int value) implements SiteConfigValue {
	}

	record TextList(List<String> values) implements SiteConfigValue {

		public TextList {
			values = List.copyOf(Objects.requireNonNull(values, "values"));
		}
	}
}
