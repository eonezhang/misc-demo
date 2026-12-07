package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 文章永久链接标识值对象（4-80 字符、小写字母数字与连字符）。
 */
public record ArticleSlug(String value) {

	public static final int MIN_LENGTH = 4;
	public static final int MAX_LENGTH = 80;
	public static final String REGEX = "^[a-z0-9]+(?:-[a-z0-9]+)*$";
	private static final Pattern PATTERN = Pattern.compile(REGEX);

	public ArticleSlug {
		Objects.requireNonNull(value, "slug");
		String trimmed = value.strip();
		if (trimmed.length() < MIN_LENGTH || trimmed.length() > MAX_LENGTH
				|| !PATTERN.matcher(trimmed).matches()) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"slug", "SLUG_INVALID_FORMAT");
		}
		value = trimmed;
	}

	/** 空白输入返回 null，允许草稿暂不指定永久链接。 */
	public static ArticleSlug ofNullable(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		return new ArticleSlug(raw);
	}

	/** 从存储还原：兼容历史已持久化格式，不再重复触发新建格式拒绝。 */
	public static ArticleSlug storedNullable(String raw) {
		return raw == null || raw.isBlank() ? null : new ArticleSlug(raw);
	}
}
