package cn.tripcrm.cms.server.wechat.application.support;

import cn.tripcrm.cms.server.wechat.application.dto.WechatAccountView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatArticleStatusView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatPreviewView;

import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.value.WechatAdaptedContent;
import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import cn.tripcrm.cms.server.wechat.domain.value.WechatContentIssue;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.value.WechatImageRef;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishQuota;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** 领域对象到应用读模型的唯一装配点；在这里完成脱敏与能力位计算。 */
@Component
public class WechatViewAssembler {

	public WechatAccountView account(Site site, WechatAccount account, Optional<WechatCredential> credential,
			WechatPublishQuota quota) {
		return new WechatAccountView(site.siteCode(), credential.isPresent(), account.enabled(),
				credential.map(value -> mask(value.appId())).orElse(null), account.defaultAuthor(),
				account.commentEnabled(), account.onlyFansCanComment(), account.lastVerifiedAt(),
				account.lastVerificationErrorCode(), account.version(), quota.limit(), quota.used(),
				quota.remaining());
	}

	public WechatJobView job(WechatSyncJob job) {
		WechatPublishStatus publishStatus = job.publishStatus() == null
				? WechatPublishStatus.NONE : job.publishStatus();
		return new WechatJobView(job.id() == null ? 0L : job.id(), job.articleId(), job.operation().name(),
				job.state().name(), job.attempts(), job.retryOfJobId(), job.remoteMediaId(),
				job.remoteArticleId(), job.remoteUrl(), job.importedArticleId(), publishStatus.name(),
				publishStatusLabel(publishStatus), job.errorCode(), job.errorMessage(),
				username(job.createdBy()), job.createdAt(), job.startedAt(), job.completedAt());
	}

	public WechatArticleStatusView status(WechatArticleSource source, WechatAccount account,
			Optional<WechatCredential> credential, WechatArticleLink link, WechatSyncJob activeJob,
			WechatPublishQuota quota) {
		List<String> blocked = new java.util.ArrayList<>();
		if (credential.isEmpty()) {
			blocked.add("ACCOUNT_NOT_CONFIGURED");
		}
		if (!account.enabled()) {
			blocked.add("ACCOUNT_DISABLED");
		}
		if (source == null) {
			blocked.add("ARTICLE_NOT_PUBLISHED");
		} else {
			if (source.slug() == null || source.slug().isBlank()) {
				blocked.add("ARTICLE_SLUG_MISSING");
			}
			if (source.subscriptionOnly()) {
				blocked.add("ACCESS_POLICY_UNSUPPORTED");
			}
			if (source.coverMediaId() == null) {
				blocked.add("COVER_REQUIRED");
			}
		}
		if (activeJob != null) {
			blocked.add("JOB_RUNNING");
		}
		if (link != null && link.publicationPending()) {
			blocked.add("PUBLICATION_PENDING");
		}
		boolean linkUsable = link != null && link.remoteMediaId() != null;
		if (linkUsable && link.publishStatus().published()) {
			blocked.add("ALREADY_PUBLISHED");
		}
		if (linkUsable && source != null && link.outOfDate(source.version())) {
			blocked.add("DRAFT_OUT_OF_DATE");
		}
		if (quota.remaining() <= 0) {
			blocked.add("QUOTA_EXCEEDED");
		}
		boolean canSubmit = linkUsable && !link.publishStatus().published() && !link.publishStatus().pending()
				&& source != null && !link.outOfDate(source.version()) && quota.remaining() > 0
				&& credential.isPresent() && account.enabled() && activeJob == null;
		WechatArticleStatusView.LinkView linkView = link == null
				? new WechatArticleStatusView.LinkView(WechatArticleLink.create(account.siteId(),
						source == null ? 0L : source.articleId(), java.time.Instant.EPOCH).state().name(),
						null, false, null, null, null, WechatPublishStatus.NONE.name(),
						publishStatusLabel(WechatPublishStatus.NONE), null, null, null)
				: new WechatArticleStatusView.LinkView(link.state().name(), link.syncedVersion(),
						source != null && link.outOfDate(source.version()), link.remoteMediaId(),
						link.remoteArticleId(), link.remoteUrl(), link.publishStatus().name(),
						publishStatusLabel(link.publishStatus()), link.publishCheckedAt(),
						link.lastSyncedAt(), link.lastErrorCode());
		return new WechatArticleStatusView(source == null ? 0L : source.articleId(),
				source == null ? 0L : source.version(), credential.isEmpty() ? "UNCONFIGURED"
						: account.enabled() ? "VERIFIED" : "DISABLED", linkView,
				activeJob == null ? null : job(activeJob), quota.remaining(),
				new WechatArticleStatusView.CapabilitiesView(blocked.isEmpty(), canSubmit,
						link != null && link.draftDeletable() && activeJob == null && account.enabled(),
						List.copyOf(blocked)));
	}

	public WechatPreviewView preview(WechatArticleSource source, String author,
			WechatAdaptedContent adapted, Long coverMediaId, String coverUrl, long coverBytes,
			java.util.Map<Long, Long> imageSizes) {
		List<WechatPreviewView.IssueView> warnings = adapted.issues().stream()
				.filter(issue -> !issue.blocking())
				.map(this::issue)
				.toList();
		List<WechatPreviewView.IssueView> blocking = adapted.issues().stream()
				.filter(WechatContentIssue::blocking)
				.map(this::issue)
				.toList();
		return new WechatPreviewView(source.articleId(), source.version(), adapted.title(), author,
				adapted.digest(), adapted.html(), source.publicUrl(),
				new WechatPreviewView.CoverView(coverMediaId, coverUrl, coverBytes, true),
				adapted.images().stream()
						.map(slot -> {
							long bytes = imageSizes.getOrDefault(slot.mediaId(), 0L);
							return new WechatPreviewView.ImageView(slot.mediaId(), bytes, true,
									bytes > 1_000_000L);
						})
						.toList(),
				warnings, blocking, !adapted.hasBlockingIssues());
	}

	private WechatPreviewView.IssueView issue(WechatContentIssue issue) {
		return new WechatPreviewView.IssueView(issue.code(), issue.message(), issue.field());
	}

	/** 前端直接展示的状态文案；状态码仍保留在 publishStatus 字段里供程序判断。 */
	public static String publishStatusLabel(WechatPublishStatus status) {
		return switch (status) {
			case NONE -> "未提交";
			case PUBLISHING -> "发布中";
			case PUBLISHED -> "已发布";
			case ORIGINALITY_FAILED -> "原创校验未通过";
			case FAILED -> "发布失败";
			case PLATFORM_REVIEW_REJECTED -> "平台审核未通过";
			case DELETED -> "已删除";
			case BANNED -> "已封禁";
		};
	}

	private static String mask(String appId) {
		int length = appId.length();
		String head = appId.substring(0, Math.min(4, length));
		String tail = length > 4 ? appId.substring(length - Math.min(4, length - 4)) : "";
		return head + "****" + tail;
	}

	private static String username(long accountId) {
		return accountId == 0 ? null : String.valueOf(accountId);
	}
}
