package cn.tripcrm.cms.server.site.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Optional;

/**
 * 站点配置的十二个键（spec §站点配置）。键自己持有"值应该长什么样"，
 * 因此校验不用散落到 controller、DTO 或数据库约束里。
 *
 * <p>明确不在这个枚举里的运维参数（媒体大小上限、缩略图尺寸、轮询周期、缓存 TTL、连接池）
 * 走 application.yml：读者或编辑能感知的才进站点配置。
 */
public enum SiteConfigKey {

	SITE_NAME("siteName", ValueKind.TEXT),
	TAGLINE("tagline", ValueKind.TEXT),
	LOGO_MEDIA_ID("logoMediaId", ValueKind.TEXT),
	ICP_NUMBER("icpNumber", ValueKind.TEXT),
	CONTACT_EMAIL("contactEmail", ValueKind.TEXT),
	FOOTER_TEXT("footerText", ValueKind.TEXT),
	DEFAULT_KEYWORDS("defaultKeywords", ValueKind.TEXT_LIST),
	TIMEZONE("timezone", ValueKind.TEXT),
	MAX_TAGS_PER_ARTICLE("maxTagsPerArticle", ValueKind.WHOLE_NUMBER),
	SUMMARY_MAX_LENGTH("summaryMaxLength", ValueKind.WHOLE_NUMBER),
	MEDIA_ACCESS_PREFIX("mediaAccessPrefix", ValueKind.TEXT),
	SITE_PUBLIC_BASE_URL("sitePublicBaseUrl", ValueKind.TEXT);

	private static final int MAX_URL_OR_EMAIL_LENGTH = 254;
	private static final int MIN_TAG_LIMIT = 5;
	private static final int MAX_TAG_LIMIT = 10;

	public enum ValueKind {

		TEXT, WHOLE_NUMBER, TEXT_LIST;

		boolean matches(SiteConfigValue value) {
			return switch (this) {
				case TEXT -> value instanceof SiteConfigValue.Text;
				case WHOLE_NUMBER -> value instanceof SiteConfigValue.WholeNumber;
				case TEXT_LIST -> value instanceof SiteConfigValue.TextList;
			};
		}
	}

	private final String code;
	private final ValueKind valueKind;

	SiteConfigKey(String code, ValueKind valueKind) {
		this.code = code;
		this.valueKind = valueKind;
	}

	/** 公开 JSON 里的键名；也是存储与留痕里的键名。 */
	public String code() {
		return code;
	}

	public ValueKind valueKind() {
		return valueKind;
	}

	public static Optional<SiteConfigKey> fromCode(String code) {
		return Arrays.stream(values()).filter(key -> key.code.equals(code)).findFirst();
	}

	public static BusinessException invalidConfig(SiteConfigKey key, SiteConfigProblem problem) {
		return BusinessException.invalidField(SiteErrorCode.INVALID_SITE_CONFIG, key.code(), problem.name())
				.withProperty("key", key.code());
	}

	/** 校验值是否满足这个键的规则；通过则静默返回，不通过抛字段级问题。 */
	public void validate(SiteConfigValue value) {
		if (value == null || !valueKind.matches(value)) {
			throw invalidConfig(this, SiteConfigProblem.VALUE_TYPE_MISMATCH);
		}
		switch (this) {
			case SITE_NAME -> requireNonBlank(text(value));
			case CONTACT_EMAIL -> validateEmail(text(value));
			case MEDIA_ACCESS_PREFIX, SITE_PUBLIC_BASE_URL -> validateHttpsUrl(text(value));
			case MAX_TAGS_PER_ARTICLE -> validateTagLimit(number(value));
			case SUMMARY_MAX_LENGTH -> validateSummaryLength(number(value));
			case TIMEZONE -> validateTimezone(text(value));
			default -> {
				// 其余文本键没有额外规则：可留空，长度也不设业务上限。
			}
		}
	}

	private void validateHttpsUrl(String value) {
		requireNonBlank(value);
		requireAtMost(value, MAX_URL_OR_EMAIL_LENGTH);
		if (!value.startsWith("https://")) {
			throw invalidConfig(this, SiteConfigProblem.URL_MUST_USE_HTTPS);
		}
		if (value.endsWith("/")) {
			throw invalidConfig(this, SiteConfigProblem.URL_MUST_NOT_END_WITH_SLASH);
		}
		// 这两个键的值会被原样拼进前台 HTML 的属性（媒体访问前缀 + 相对地址、canonical/og:url）。
		// 引号/尖括号/反引号/空白足以从属性值里逃逸并写入新属性，因此在写入边界就挡住，
		// 而不是依赖将来每一个读路径都记得转义。合法的查询串（& ? = %）不受影响。
		for (int index = 0; index < value.length(); index++) {
			char character = value.charAt(index);
			if (character == '"' || character == '\'' || character == '<' || character == '>'
					|| character == '`' || character <= 0x20 || character == 0x7f) {
				throw invalidConfig(this, SiteConfigProblem.URL_CONTAINS_UNSAFE_CHARACTER);
			}
		}
	}

	private void validateEmail(String value) {
		requireNonBlank(value);
		requireAtMost(value, MAX_URL_OR_EMAIL_LENGTH);
	}

	private void validateTagLimit(int value) {
		if (value < MIN_TAG_LIMIT || value > MAX_TAG_LIMIT) {
			throw invalidConfig(this, SiteConfigProblem.TAG_LIMIT_OUT_OF_RANGE);
		}
	}

	private void validateSummaryLength(int value) {
		if (value <= 0) {
			throw invalidConfig(this, SiteConfigProblem.SUMMARY_LIMIT_NOT_POSITIVE);
		}
	}

	private void validateTimezone(String value) {
		try {
			ZoneId.of(value);
		} catch (DateTimeException invalid) {
			throw invalidConfig(this, SiteConfigProblem.UNKNOWN_TIMEZONE);
		}
	}

	private void requireNonBlank(String value) {
		if (value.isBlank()) {
			throw invalidConfig(this, SiteConfigProblem.VALUE_REQUIRED);
		}
	}

	private void requireAtMost(String value, int maxLength) {
		if (value.length() > maxLength) {
			throw invalidConfig(this, SiteConfigProblem.VALUE_TOO_LONG);
		}
	}

	private static String text(SiteConfigValue value) {
		return ((SiteConfigValue.Text) value).value();
	}

	private static int number(SiteConfigValue value) {
		return ((SiteConfigValue.WholeNumber) value).value();
	}
}
