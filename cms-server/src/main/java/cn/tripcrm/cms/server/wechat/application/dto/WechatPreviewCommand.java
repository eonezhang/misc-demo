package cn.tripcrm.cms.server.wechat.application.dto;

/** 预览入参：版本用于防止预览过期内容，coverMediaId 为空表示沿用文章封面。 */
public record WechatPreviewCommand(long expectedVersion, Long coverMediaId) {
}
