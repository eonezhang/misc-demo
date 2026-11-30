package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "公众号凭证验证响应")
public record WechatVerificationResponse(boolean verified, Instant checkedAt, String errorCode, String message) {
}
