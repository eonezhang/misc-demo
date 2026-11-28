package cn.tripcrm.cms.server.common;

import cn.tripcrm.cms.server.common.error.ErrorCode;
import cn.tripcrm.cms.server.common.error.ErrorCodeRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 守护所有 {@link ErrorCode} 在注册表与中英文消息资源中的完整性，
 * 确保任意新增错误码都不会遗漏国际化文案或占位符越界。
 */
class ErrorCodeCatalogTest {

	private static final Pattern PLACEHOLDER_INDEX = Pattern.compile("\\{(\\d+)(?:,|})");

	@Test
	void everyRegisteredErrorCodeHasCompleteChineseAndEnglishMessagesAndValidPlaceholders() throws IOException {
		ErrorCodeRegistry registry = new ErrorCodeRegistry();
		assertThat(registry.all()).isNotEmpty();

		Properties zh = loadProperties("messages.properties");
		Properties en = loadProperties("messages_en.properties");

		for (ErrorCode errorCode : registry.all()) {
			assertThat(errorCode.code()).isNotBlank();
			assertThat(errorCode.httpStatus()).isBetween(100, 599);

			String titleKey = errorCode.messageKey() + ".title";
			String detailKey = errorCode.messageKey() + ".detail";

			assertThat(zh.getProperty(titleKey))
					.as("zh title for %s", errorCode.code())
					.isNotBlank();
			assertThat(zh.getProperty(detailKey))
					.as("zh detail for %s", errorCode.code())
					.isNotBlank();
			assertThat(en.getProperty(titleKey))
					.as("en title for %s", errorCode.code())
					.isNotBlank();
			assertThat(en.getProperty(detailKey))
					.as("en detail for %s", errorCode.code())
					.isNotBlank();

			assertPlaceholdersInBounds(errorCode, zh.getProperty(titleKey), Locale.SIMPLIFIED_CHINESE);
			assertPlaceholdersInBounds(errorCode, zh.getProperty(detailKey), Locale.SIMPLIFIED_CHINESE);
			assertPlaceholdersInBounds(errorCode, en.getProperty(titleKey), Locale.ENGLISH);
			assertPlaceholdersInBounds(errorCode, en.getProperty(detailKey), Locale.ENGLISH);
		}
	}

	private static void assertPlaceholdersInBounds(ErrorCode errorCode, String template, Locale locale) {
		Matcher matcher = PLACEHOLDER_INDEX.matcher(template);
		while (matcher.find()) {
			int index = Integer.parseInt(matcher.group(1));
			assertThat(index)
					.as("placeholder index in %s (%s): %s", errorCode.code(), locale, template)
					.isLessThan(errorCode.messageArgNames().size());
		}
	}

	private static Properties loadProperties(String resourcePath) throws IOException {
		Properties properties = new Properties();
		try (var reader = new InputStreamReader(new ClassPathResource(resourcePath).getInputStream(),
				StandardCharsets.UTF_8)) {
			properties.load(reader);
		}
		return properties;
	}
}
