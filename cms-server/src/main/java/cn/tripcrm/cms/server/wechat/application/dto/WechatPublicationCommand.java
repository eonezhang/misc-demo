package cn.tripcrm.cms.server.wechat.application.dto;

/** 一次发布提交的入参；调用方必须显式确认不可逆。 */
public record WechatPublicationCommand(long expectedVersion, boolean confirmIrreversible) {
}
