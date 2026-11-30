package cn.tripcrm.cms.server.wechat.domain.value;

/** 内容适配过程中的一条提示或阻断问题；blocking 为 true 时禁止创建同步任务。 */
public record WechatContentIssue(String code, String message, String field, boolean blocking) {
}
