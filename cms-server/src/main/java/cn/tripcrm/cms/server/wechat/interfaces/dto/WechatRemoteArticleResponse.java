package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "公众号远程文章摘要")
public record WechatRemoteArticleResponse(String source, String sourceId, String title, String author,
		String digest, String coverUrl, Instant updatedAt, boolean imported, Long importedArticleId,
		String remoteUrl) {
}
