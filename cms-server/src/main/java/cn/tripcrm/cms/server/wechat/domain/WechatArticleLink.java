package cn.tripcrm.cms.server.wechat.domain;

import cn.tripcrm.cms.server.wechat.domain.value.WechatLinkState;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.Objects;

/**
 * 一篇文章在公众号侧的外部身份与同步水位。remoteMediaId 指向草稿，remoteArticleId 指向已发布内容；
 * 两者生命周期不同，不能混用。publishId 是 freepublish 的异步任务标识，只用于回查发布结果。
 * 不可变，状态由方法推导。
 */
public record WechatArticleLink(Long id, Long siteId, long articleId, long syncedVersion,
		String remoteMediaId, String remoteArticleId, String remoteUrl, Instant remoteUpdatedAt,
		WechatPublishStatus publishStatus, String publishId, Instant publishCheckedAt,
		Instant lastSyncedAt, String lastErrorCode, String contentHash, Instant createdAt,
		Instant updatedAt) {

	public WechatArticleLink {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(createdAt, "createdAt");
		Objects.requireNonNull(updatedAt, "updatedAt");
		publishStatus = publishStatus == null ? WechatPublishStatus.NONE : publishStatus;
	}

	public static WechatArticleLink create(Long siteId, long articleId, Instant now) {
		return new WechatArticleLink(null, siteId, articleId, 0, null, null, null, null,
				WechatPublishStatus.NONE, null, null, null, null, null, now, now);
	}

	public WechatArticleLink markDraftSynced(String mediaId, long version, String hash,
			Instant remoteUpdatedAt, Instant at) {
		Objects.requireNonNull(mediaId, "mediaId");
		boolean keepPublication = publishStatus.published() || publishStatus.pending();
		return new WechatArticleLink(id, siteId, articleId, version, mediaId, remoteArticleId, remoteUrl,
				remoteUpdatedAt, keepPublication ? publishStatus : WechatPublishStatus.NONE,
				keepPublication ? publishId : null, keepPublication ? publishCheckedAt : null,
				at, null, hash, createdAt, at);
	}

	public WechatArticleLink markPublishSubmitted(String publishId, Instant at) {
		Objects.requireNonNull(publishId, "publishId");
		requireRemoteMediaId();
		return new WechatArticleLink(id, siteId, articleId, syncedVersion, remoteMediaId, remoteArticleId,
				remoteUrl, remoteUpdatedAt, WechatPublishStatus.PUBLISHING, publishId, at, lastSyncedAt,
				null, contentHash, createdAt, at);
	}

	/** 回填 freepublish/get 的结果；articleId/url 为空时保留旧值，避免一次不完整响应抹掉已发布事实。 */
	public WechatArticleLink markPublishChecked(WechatPublishStatus status, String articleId, String url,
			Instant at) {
		Objects.requireNonNull(status, "status");
		String nextArticleId = blank(articleId) ? remoteArticleId : articleId;
		String nextUrl = blank(url) ? remoteUrl : url;
		return new WechatArticleLink(id, siteId, this.articleId, syncedVersion, remoteMediaId, nextArticleId,
				nextUrl, remoteUpdatedAt, status, publishId, at, lastSyncedAt, lastErrorCode, contentHash,
				createdAt, at);
	}

	public WechatArticleLink markPublished(String articleId, String url, WechatPublishStatus status,
			Instant at) {
		return markPublishChecked(status, articleId, url, at);
	}

	/** 草稿在公众号侧已删除：清掉草稿身份，发布事实与发布任务标识保持不变。 */
	public WechatArticleLink markDraftDeleted(Instant at) {
		return new WechatArticleLink(id, siteId, articleId, syncedVersion, null, remoteArticleId, remoteUrl,
				null, publishStatus, publishId, publishCheckedAt, lastSyncedAt, null, contentHash, createdAt,
				at);
	}

	public WechatArticleLink markFailure(String code, Instant at) {
		return new WechatArticleLink(id, siteId, articleId, syncedVersion, remoteMediaId, remoteArticleId,
				remoteUrl, remoteUpdatedAt, publishStatus, publishId, publishCheckedAt, lastSyncedAt, code,
				contentHash, createdAt, at);
	}

	/** 公众号侧草稿的 update_time 比本地记录更晚（或本地还没有记录）时视为被修改。 */
	public boolean remoteModified(Instant latestRemoteUpdatedAt) {
		if (latestRemoteUpdatedAt == null) {
			return false;
		}
		return remoteUpdatedAt == null || latestRemoteUpdatedAt.isAfter(remoteUpdatedAt);
	}

	public boolean outOfDate(long articleVersion) {
		return syncedVersion != articleVersion;
	}

	public boolean draftDeletable() {
		return remoteMediaId != null && !publishStatus.published() && !publishStatus.pending();
	}

	/** 发布异步任务仍在处理中；此期间不允许再同步草稿，避免覆盖发布依据。 */
	public boolean publicationPending() {
		return publishStatus.pending() && publishId != null;
	}

	public void requireRemoteMediaId() {
		if (remoteMediaId == null) {
			throw new BusinessException(WechatErrorCode.WECHAT_DRAFT_NOT_FOUND);
		}
	}

	public void requireSyncedVersion(long expectedVersion) {
		if (remoteMediaId == null) {
			throw new BusinessException(WechatErrorCode.WECHAT_DRAFT_NOT_FOUND);
		}
		if (syncedVersion != expectedVersion) {
			throw new BusinessException(WechatErrorCode.WECHAT_DRAFT_OUT_OF_DATE);
		}
	}

	public WechatLinkState state() {
		// 已发布状态优先于草稿身份：发布后的远端草稿可以被清掉，但线上事实不能因此消失。
		if (publishStatus.published()) {
			return WechatLinkState.PUBLISHED;
		}
		if (publishStatus.pending()) {
			return WechatLinkState.PUBLISHING;
		}
		if (remoteMediaId == null) {
			return WechatLinkState.NOT_SYNCED;
		}
		return switch (publishStatus) {
			case DELETED, BANNED -> WechatLinkState.REMOTE_DELETED;
			case ORIGINALITY_FAILED, FAILED, PLATFORM_REVIEW_REJECTED -> WechatLinkState.FAILED;
			default -> WechatLinkState.DRAFT_SYNCED;
		};
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}
}
