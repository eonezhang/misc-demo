package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

/** 文章标题值对象（非空、去首尾空白、不超过 200 字符）。 */
public record ArticleTitle(String value) {

	public static final int MAX_LENGTH = 200;

	public ArticleTitle {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"title", "TITLE_REQUIRED");
		}
		String trimmed = value.strip();
		if (trimmed.length() > MAX_LENGTH) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"title", "TITLE_TOO_LONG");
		}
		value = trimmed;
	}
}
