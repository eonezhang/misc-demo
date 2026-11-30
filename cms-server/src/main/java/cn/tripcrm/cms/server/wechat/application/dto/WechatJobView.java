package cn.tripcrm.cms.server.wechat.application.dto;

import java.time.Instant;

/** 任务读模型；错误文本只来自我们自己的安全映射。 */
public record WechatJobView(long jobId, long articleId, String operation, String state, int attempts,
		Long retryOfJobId, String remoteMediaId, String remoteArticleId, String remoteUrl,
		Long importedArticleId, String publishStatus, String publishStatusLabel, String errorCode,
		String errorMessage, String createdBy, Instant createdAt, Instant startedAt, Instant completedAt) {
}
