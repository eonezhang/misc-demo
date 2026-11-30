package cn.tripcrm.cms.server.wechat.application.dto;

import java.time.Instant;

/** 验证动作的结果对象：失败不是 HTTP 错误，而是 verified=false + 可操作的错误码。 */
public record WechatVerificationView(boolean verified, Instant checkedAt, String errorCode, String message) {
}
