package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "公众号账号状态响应")
public record WechatAccountResponse(
		String siteCode,
		boolean configured,
		boolean enabled,
		String appIdMasked,
		String defaultAuthor,
		boolean commentEnabled,
		boolean onlyFansCanComment,
		Instant lastVerifiedAt,
		String lastVerificationErrorCode,
		long version,
		int publishLimit,
		int publishUsed,
		int publishRemaining
) {
}
