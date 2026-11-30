package cn.tripcrm.cms.server.wechat.domain.value;

/** freepublish/get 的结果：状态、发布后的文章 ID 与地址。 */
public record WechatPublicationResult(String publishId, WechatPublishStatus status, String articleId,
		String articleUrl) {
}
