package cn.tripcrm.cms.server.wechat.domain;

import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncJobState;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.Objects;

/**
 * 一次外部写操作的持久化任务。重试永远产生新任务，旧任务保留审计链；
 * UNKNOWN 只能由人工在确认公众号后台结果后重试。
 * confirmOverwriteRemote 是操作级确认，随任务固化，执行器在事务外读取。
 */
public record WechatSyncJob(Long id, Long siteId, long articleId, WechatSyncOperation operation,
		String dedupeKey, WechatSyncJobState state, int attempts, Instant leaseExpiresAt,
		Instant nextAttemptAt, Long retryOfJobId, String remoteMediaId, String remoteArticleId,
		String remoteUrl, Long importedArticleId, WechatPublishStatus publishStatus,
		boolean confirmOverwriteRemote, String errorCode, String errorMessage, long createdBy,
		Instant createdAt, Instant startedAt, Instant completedAt) {

	public WechatSyncJob {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(operation, "operation");
		Objects.requireNonNull(dedupeKey, "dedupeKey");
		Objects.requireNonNull(state, "state");
		Objects.requireNonNull(createdAt, "createdAt");
	}

	public static WechatSyncJob create(Long siteId, long articleId, WechatSyncOperation operation,
			String dedupeKey, long createdBy, Instant now) {
		return create(siteId, articleId, operation, dedupeKey, false, createdBy, now);
	}

	public static WechatSyncJob create(Long siteId, long articleId, WechatSyncOperation operation,
			String dedupeKey, boolean confirmOverwriteRemote, long createdBy, Instant now) {
		return new WechatSyncJob(null, siteId, articleId, operation, dedupeKey, WechatSyncJobState.PENDING,
				0, null, now, null, null, null, null, null, WechatPublishStatus.NONE,
				confirmOverwriteRemote, null, null, createdBy, now, null, null);
	}

	public WechatSyncJob succeed(String mediaId, String remoteArticleId, String url, Long importedArticleId,
			WechatPublishStatus status, Instant at) {
		requireRunnable();
		return new WechatSyncJob(id, siteId, articleId, operation, dedupeKey, WechatSyncJobState.SUCCEEDED,
				attempts, null, null, retryOfJobId, mediaId, remoteArticleId, url, importedArticleId,
				status == null ? WechatPublishStatus.NONE : status, confirmOverwriteRemote, null, null,
				createdBy, createdAt, startedAt, at);
	}

	public WechatSyncJob fail(String code, String message, Instant at) {
		requireRunnable();
		return terminal(WechatSyncJobState.FAILED, code, message, at);
	}

	public WechatSyncJob unknown(String code, String message, Instant at) {
		requireRunnable();
		return terminal(WechatSyncJobState.UNKNOWN, code, message, at);
	}

	/** 人工重试：新任务继承外部身份、操作类型与覆盖确认，并通过 retryOfJobId 指向本次任务。 */
	public WechatSyncJob retry(long actorId, Instant now) {
		return retry(actorId, now, false);
	}

	/** 公众号草稿被修改后的人工重试：覆盖确认只增不减，避免重试悄悄丢掉上一次确认。 */
	public WechatSyncJob retry(long actorId, Instant now, boolean confirmOverwriteRemote) {
		if (!state.retryable()) {
			throw new BusinessException(WechatErrorCode.WECHAT_JOB_NOT_RETRYABLE);
		}
		return new WechatSyncJob(null, siteId, articleId, operation, dedupeKey, WechatSyncJobState.PENDING,
				0, null, now, id, remoteMediaId, remoteArticleId, remoteUrl, importedArticleId,
				publishStatus, this.confirmOverwriteRemote || confirmOverwriteRemote, null, null, actorId,
				now, null, null);
	}

	private WechatSyncJob terminal(WechatSyncJobState next, String code, String message, Instant at) {
		return new WechatSyncJob(id, siteId, articleId, operation, dedupeKey, next, attempts, null, null,
				retryOfJobId, remoteMediaId, remoteArticleId, remoteUrl, importedArticleId, publishStatus,
				confirmOverwriteRemote, code, message, createdBy, createdAt, startedAt, at);
	}

	private void requireRunnable() {
		if (state != WechatSyncJobState.RUNNING) {
			throw new IllegalStateException("job must be RUNNING before completion: " + state);
		}
	}
}
