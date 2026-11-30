package cn.tripcrm.cms.server.wechat.application.dto;

import java.time.Instant;

/** 远程列表条目的应用读模型。 */
public record WechatRemoteArticleView(String source, String sourceId, String title, String author,
		String digest, String coverUrl, Instant updatedAt, boolean imported, Long importedArticleId,
		String remoteUrl) {
}
