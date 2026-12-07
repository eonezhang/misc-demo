package cn.tripcrm.cms.server.article.domain.value;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

import java.util.Locale;

/**
 * 文章的可见性策略（GLOSSARY: AccessPolicy）：FREE 正文对所有人开放，SUBSCRIBED 正文仅 Subscriber 开放。
 * 默认 FREE；本期两个取值就足够，不引入"按段落"之类的分级。
 */
public enum AccessPolicy {

	FREE, SUBSCRIBED;

	public static AccessPolicy fromCode(String code) {
		if (code == null || code.isBlank()) {
			return FREE;
		}
		try {
			return valueOf(code.strip().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException unknown) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"accessPolicy", "ACCESS_POLICY_INVALID");
		}
	}
}
