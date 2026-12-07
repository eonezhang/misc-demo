package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

/** 站点级单篇文章标签数量上限值对象。 */
public record TagLimit(int maxTags) {

	public TagLimit {
		if (maxTags <= 0) {
			throw new IllegalArgumentException("maxTags must be positive: " + maxTags);
		}
	}

	public boolean exceededBy(int count) {
		return count > maxTags;
	}

	public void verifyAttachmentCount(int count) {
		if (exceededBy(count)) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_TAG_LIMIT_EXCEEDED, maxTags, count);
		}
	}
}
