package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.article.domain.value.EffectiveSeo;
import cn.tripcrm.cms.server.common.error.BusinessException;

import java.util.ArrayList;
import java.util.List;

/**
 * 文章可选的 SEO 四项：标题、描述、关键词、分享图。长度上限是领域规则，
 * 留空时由 {@link #effective(String, String, String)} 按固定规则兜底——
 * 兜底模板（标题拼站名、描述取摘要截断）不作为可配字符串暴露。
 */
public record SeoMetadata(String title, String description, List<String> keywords, Long shareImageMediaId) {

	public static final int MAX_TITLE_LENGTH = 70;
	public static final int MAX_DESCRIPTION_LENGTH = 170;
	public static final int MAX_KEYWORDS = 10;
	public static final int MAX_KEYWORD_LENGTH = 30;
	private static final int FALLBACK_DESCRIPTION_LENGTH = 160;

	public SeoMetadata {
		title = blankToNull(trimmed(title, "seoTitle", "SEO_TITLE_TOO_LONG", MAX_TITLE_LENGTH));
		description = blankToNull(trimmed(description, "seoDescription", "SEO_DESCRIPTION_TOO_LONG",
				MAX_DESCRIPTION_LENGTH));
		keywords = validatedKeywords(keywords);
	}

	/** 空 SEO：四个字段全部留空，读路径按兜底规则补齐。 */
	public static SeoMetadata empty() {
		return new SeoMetadata(null, null, List.of(), null);
	}

	/**
	 * 有效 SEO：标题留空拼站名，描述留空取摘要截断至 160 字符。
	 * 模板是代码里的常量，不读站点配置，也不允许调用方覆盖。
	 */
	public EffectiveSeo effective(String articleTitle, String siteName, String summary) {
		return new EffectiveSeo(effectiveTitle(articleTitle, siteName), effectiveDescription(summary));
	}

	private String effectiveTitle(String articleTitle, String siteName) {
		if (title != null) {
			return title;
		}
		if (siteName == null || siteName.isBlank()) {
			return articleTitle;
		}
		return articleTitle + " | " + siteName;
	}

	private String effectiveDescription(String summary) {
		if (description != null) {
			return description;
		}
		if (summary == null) {
			return null;
		}
		return truncate(summary.strip(), FALLBACK_DESCRIPTION_LENGTH);
	}

	/** 关键词按提交顺序原样保留，不静默去重或截断：超过上限就是 400，让作者自己删。 */
	private static List<String> validatedKeywords(List<String> keywords) {
		if (keywords == null) {
			return List.of();
		}
		if (keywords.size() > MAX_KEYWORDS) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"seoKeywords", "TOO_MANY_KEYWORDS");
		}
		List<String> validated = new ArrayList<>(keywords.size());
		for (String keyword : keywords) {
			if (keyword == null || keyword.isBlank()) {
				throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
						"seoKeywords", "KEYWORD_REQUIRED");
			}
			String trimmed = keyword.strip();
			if (trimmed.length() > MAX_KEYWORD_LENGTH) {
				throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
						"seoKeywords", "KEYWORD_TOO_LONG");
			}
			validated.add(trimmed);
		}
		return List.copyOf(validated);
	}

	private static String trimmed(String value, String field, String tooLongReason, int maxLength) {
		if (value == null) {
			return null;
		}
		String trimmed = value.strip();
		if (trimmed.length() > maxLength) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST, field, tooLongReason);
		}
		return trimmed;
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	private static String truncate(String value, int maxLength) {
		if (value.codePointCount(0, value.length()) <= maxLength) {
			return value;
		}
		int end = value.offsetByCodePoints(0, maxLength);
		return value.substring(0, end);
	}
}
