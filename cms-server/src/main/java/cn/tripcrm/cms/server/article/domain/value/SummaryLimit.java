package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

/** 站点级文章摘要长度上限值对象（按 Unicode 码点计数）。 */
public record SummaryLimit(int maxLength) {

	public SummaryLimit {
		if (maxLength <= 0) {
			throw new IllegalArgumentException("summary maxLength must be positive: " + maxLength);
		}
	}

	public void verify(String summary) {
		if (summary != null && summary.codePointCount(0, summary.length()) > maxLength) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"summary", "SUMMARY_TOO_LONG");
		}
	}
}
