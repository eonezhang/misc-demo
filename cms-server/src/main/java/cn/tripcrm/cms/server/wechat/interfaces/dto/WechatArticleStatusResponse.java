package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "文章公众号同步状态响应")
public record WechatArticleStatusResponse(long articleId, long articleVersion, String accountState,
		LinkView link, WechatJobResponse activeJob, int publishRemaining, CapabilitiesView capabilities) {

	public record LinkView(String state, Long syncedVersion, boolean outOfDate, String remoteMediaId,
			String remoteArticleId, String remoteUrl, String publishStatus, String publishStatusLabel,
			Instant publishCheckedAt, Instant lastSyncedAt, String lastErrorCode) {
	}

	public record CapabilitiesView(boolean canSyncDraft, boolean canSubmitPublication,
			boolean canDeleteDraft, List<String> blockedReasons) {
	}
}
