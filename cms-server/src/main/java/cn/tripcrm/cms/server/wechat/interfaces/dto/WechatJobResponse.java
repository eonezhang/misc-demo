package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "公众号同步任务响应")
public record WechatJobResponse(long jobId, long articleId, String operation, String state, int attempts,
		Long retryOfJobId, String remoteMediaId, String remoteArticleId, String remoteUrl,
		Long importedArticleId, String publishStatus, String publishStatusLabel, String errorCode,
		String errorMessage, String createdBy, Instant createdAt, Instant startedAt, Instant completedAt) {
}
