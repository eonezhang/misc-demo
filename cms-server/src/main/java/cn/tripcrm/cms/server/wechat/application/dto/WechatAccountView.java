package cn.tripcrm.cms.server.wechat.application.dto;

import java.time.Instant;

/** 后台账号视图：只有掩码后的 appId，密钥与 token 永不进入。 */
public record WechatAccountView(String siteCode, boolean configured, boolean enabled, String appIdMasked,
		String defaultAuthor, boolean commentEnabled, boolean onlyFansCanComment, Instant lastVerifiedAt,
		String lastVerificationErrorCode, long version, int publishLimit, int publishUsed,
		int publishRemaining) {
}
