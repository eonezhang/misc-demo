package cn.tripcrm.cms.server.wechat.application.dto;

import java.time.Instant;
import java.util.List;

/** 文章维度的公众号状态视图；能力位由服务端算好，前端不复制业务规则。 */
public record WechatArticleStatusView(long articleId, long articleVersion, String accountState,
		LinkView link, WechatJobView activeJob, int publishRemaining, CapabilitiesView capabilities) {

	public record LinkView(String state, Long syncedVersion, boolean outOfDate, String remoteMediaId,
			String remoteArticleId, String remoteUrl, String publishStatus, String publishStatusLabel,
			Instant publishCheckedAt, Instant lastSyncedAt, String lastErrorCode) {
	}

	public record CapabilitiesView(boolean canSyncDraft, boolean canSubmitPublication,
			boolean canDeleteDraft, List<String> blockedReasons) {
	}
}
