package cn.tripcrm.cms.server.wechat.application.dto;

import java.time.Instant;

/** 远程详情：contentPreview 是经转换后的 Markdown 纯文本，只用于后台对照，不是发布内容。 */
public record WechatRemoteDetailView(String source, String sourceId, String title, String author,
		String digest, String contentPreview, String contentSourceUrl, String coverUrl, Instant updatedAt,
		boolean imported, Long importedArticleId, String remoteUrl) {
}
