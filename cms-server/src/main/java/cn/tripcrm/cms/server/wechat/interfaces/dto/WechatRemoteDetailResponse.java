package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "公众号远程文章详情；contentPreview 为净化后的 Markdown 文本")
public record WechatRemoteDetailResponse(String source, String sourceId, String title, String author,
		String digest, String contentPreview, String contentSourceUrl, String coverUrl, Instant updatedAt,
		boolean imported, Long importedArticleId, String remoteUrl) {
}
