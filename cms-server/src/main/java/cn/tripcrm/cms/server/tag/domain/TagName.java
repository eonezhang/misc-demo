package cn.tripcrm.cms.server.tag.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.util.Locale;

/**
 * 标签名称值对象：持有显示名（去首尾 Unicode 空白，1–30 码点）与归一化名称（{@link Locale#ROOT} 小写）。
 * 不做繁简归一或同义词折合。
 */
public record TagName(String display, String normalized) {

	public static final int MAX_LENGTH = 30;

	public static TagName of(String rawName) {
		if (rawName == null || rawName.isBlank()) {
			throw BusinessException.invalidField(TagErrorCode.INVALID_TAG_REQUEST, "name", "NAME_REQUIRED");
		}
		String trimmed = rawName.strip();
		if (trimmed.codePointCount(0, trimmed.length()) > MAX_LENGTH) {
			throw BusinessException.invalidField(TagErrorCode.INVALID_TAG_REQUEST, "name", "NAME_TOO_LONG");
		}
		return new TagName(trimmed, trimmed.toLowerCase(Locale.ROOT));
	}
}
