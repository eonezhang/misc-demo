package cn.tripcrm.cms.server.wechat.domain.value;

/** 草稿箱接口要求的一篇图文消息；contentHtml 里的图片已经换成微信图床 URL。 */
public record WechatDraft(String title, String author, String digest, String contentHtml,
		String contentSourceUrl, String thumbMediaId, boolean needOpenComment, boolean onlyFansCanComment) {
}
