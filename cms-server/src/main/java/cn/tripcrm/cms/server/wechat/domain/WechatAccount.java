package cn.tripcrm.cms.server.wechat.domain;

import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.Objects;

/**
 * 站点级公众号设置聚合。凭证本身不在这里（属于部署配置），这里只承载可被后台编辑的非敏感行为设置。
 * 不可变；版本号由领域守卫，持久化层用同一版本号做条件更新。
 */
public record WechatAccount(Long siteId, boolean enabled, String defaultAuthor, boolean commentEnabled,
		boolean onlyFansCanComment, long version, long updatedBy, Instant lastVerifiedAt,
		String lastVerificationErrorCode, Instant createdAt, Instant updatedAt) {

	public static final int MAX_AUTHOR_LENGTH = 8;

	public WechatAccount {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(createdAt, "createdAt");
		Objects.requireNonNull(updatedAt, "updatedAt");
	}

	public static WechatAccount create(Long siteId, Instant now) {
		return new WechatAccount(siteId, true, null, false, false, 0, 0, null, null, now, now);
	}

	/** 编辑非敏感设置；版本过期直接冲突，不做自动合并。 */
	public WechatAccount revise(boolean enabled, String defaultAuthor, boolean commentEnabled,
			boolean onlyFansCanComment, long expectedVersion, long editorId, Instant at) {
		requireVersion(expectedVersion);
		String author = normalizeAuthor(defaultAuthor);
		if (onlyFansCanComment && !commentEnabled) {
			throw BusinessException.invalidField(WechatErrorCode.INVALID_WECHAT_REQUEST,
					"onlyFansCanComment", "WECHAT_ONLY_FANS_REQUIRES_COMMENTS");
		}
		return new WechatAccount(siteId, enabled, author, commentEnabled, onlyFansCanComment,
				version + 1, editorId, lastVerifiedAt, lastVerificationErrorCode, createdAt, at);
	}

	/** 验证结果的留痕；只存错误码，不存 token 或微信原始响应。 */
	public WechatAccount markVerified(Instant at, String errorCode) {
		return new WechatAccount(siteId, enabled, defaultAuthor, commentEnabled, onlyFansCanComment,
				version, updatedBy, at, errorCode, createdAt, at);
	}

	public void requireEnabled() {
		if (!enabled) {
			throw new BusinessException(WechatErrorCode.WECHAT_ACCOUNT_DISABLED);
		}
	}

	public void requireVersion(long expectedVersion) {
		if (expectedVersion != version) {
			throw new BusinessException(WechatErrorCode.WECHAT_SETTINGS_VERSION_CONFLICT,
					version, updatedBy);
		}
	}

	public String authorOr(String fallback) {
		return defaultAuthor == null || defaultAuthor.isBlank() ? fallback : defaultAuthor;
	}

	private static String normalizeAuthor(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.strip();
		if (trimmed.length() > MAX_AUTHOR_LENGTH) {
			throw BusinessException.invalidField(WechatErrorCode.INVALID_WECHAT_REQUEST,
					"defaultAuthor", "WECHAT_AUTHOR_TOO_LONG");
		}
		return trimmed.isBlank() ? null : trimmed;
	}
}
