package cn.tripcrm.cms.server.wechat.application.dto;

/** 公众号 HTTP 出站响应（只保留状态码与文本体）。 */
public record WechatHttpResponse(int status, String body) {
}
