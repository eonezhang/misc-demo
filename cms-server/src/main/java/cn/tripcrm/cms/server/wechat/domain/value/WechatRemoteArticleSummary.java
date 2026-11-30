package cn.tripcrm.cms.server.wechat.domain.value;

import java.time.Instant;

/** 远程列表条目；sourceId 在 DRAFT 下是 media_id，在 PUBLISHED 下是 article_id。 */
public record WechatRemoteArticleSummary(WechatRemoteSource source, String sourceId, String title,
		String author, String digest, String coverUrl, Instant updatedAt, boolean imported,
		Long importedArticleId, String remoteUrl) {
}
