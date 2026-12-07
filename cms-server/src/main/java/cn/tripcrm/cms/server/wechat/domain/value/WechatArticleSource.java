package cn.tripcrm.cms.server.wechat.domain.value;

import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;

import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.common.error.BusinessException;

import java.util.Objects;

/** 出站同步要发送的线上内容快照；只含适配所需字段，不把文章聚合整个搬进公众号模块。 */
public record WechatArticleSource(Long siteId, long articleId, long version, long updatedBy, String slug,
		String title, String summary, String bodyHtml, Long coverMediaId, String accessPolicy,
		String publicUrl) {

	public WechatArticleSource {
		Objects.requireNonNull(siteId, "siteId");
	}

	public boolean subscriptionOnly() {
		return "SUBSCRIBED".equalsIgnoreCase(accessPolicy);
	}

	public WechatArticleSource withCoverMediaId(Long coverMediaId) {
		return new WechatArticleSource(siteId, articleId, version, updatedBy, slug, title, summary, bodyHtml,
				coverMediaId, accessPolicy, publicUrl);
	}

	public void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new BusinessException(ArticleErrorCode.ARTICLE_VERSION_CONFLICT,
					articleId, version, String.valueOf(updatedBy));
		}
	}

	public void requirePublishable() {
		if (slug == null || slug.isBlank()) {
			throw BusinessException.invalidField(WechatErrorCode.INVALID_WECHAT_REQUEST,
					"slug", "WECHAT_ARTICLE_SLUG_MISSING");
		}
		if (subscriptionOnly()) {
			throw BusinessException.invalidField(WechatErrorCode.INVALID_WECHAT_REQUEST,
					"accessPolicy", "WECHAT_ACCESS_POLICY_UNSUPPORTED");
		}
		if (coverMediaId == null) {
			throw BusinessException.invalidField(WechatErrorCode.INVALID_WECHAT_REQUEST,
					"coverMediaId", "WECHAT_COVER_REQUIRED");
		}
	}
}
