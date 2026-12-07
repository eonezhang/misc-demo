package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

/**
 * 打回理由：必填、去首尾空白；规格没有给它长度上限，因此不发明一个。
 * 做成值对象是为了让"入库的理由"与"校验过的理由"是同一个值。
 */
public record ReviewReason(String value) {

	public ReviewReason {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"reason", "REASON_REQUIRED");
		}
		value = value.strip();
	}
}
