package cn.tripcrm.cms.server.wechat.application.job;

import cn.tripcrm.cms.server.wechat.application.dto.WechatMediaBytes;
import cn.tripcrm.cms.server.wechat.application.port.WechatArticleSourcePort;
import cn.tripcrm.cms.server.wechat.application.port.WechatContentAdapterPort;
import cn.tripcrm.cms.server.wechat.application.port.WechatCredentialPort;
import cn.tripcrm.cms.server.wechat.application.port.WechatMediaBytesPort;
import cn.tripcrm.cms.server.wechat.application.support.WechatPublicUrlProvider;
import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.application.error.WechatTransportException;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamException;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamError;
import cn.tripcrm.cms.server.wechat.application.WechatTokenService;

import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatAccountRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatAdaptedContent;
import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatArticleLinkRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.value.WechatDraft;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.port.WechatGateway;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatImageCacheRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatImageRef;
import cn.tripcrm.cms.server.wechat.domain.value.WechatImageSlot;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublicationResult;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishStatus;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;

/**
 * 一个已领取任务的执行器。事务边界之外运行：所有微信 HTTP 都不占数据库连接；
 * 只在任务结尾写回本地状态。整篇内容、token 与密钥都不进日志。
 */
@Component
public class WechatJobExecutor {

	private static final Logger log = LoggerFactory.getLogger(WechatJobExecutor.class);

	private final WechatSyncJobRepository jobs;
	private final WechatArticleLinkRepository links;
	private final WechatAccountRepository accounts;
	private final WechatCredentialPort credentials;
	private final WechatArticleSourcePort sources;
	private final WechatMediaBytesPort mediaBytes;
	private final WechatContentAdapterPort adapter;
	private final WechatImageCacheRepository imageCache;
	private final WechatGateway gateway;
	private final WechatTokenService tokens;
	private final WechatPublicUrlProvider publicUrls;
	private final WechatImportProcessor importProcessor;
	private final WechatProperties properties;
	private final Clock clock;

	public WechatJobExecutor(WechatSyncJobRepository jobs, WechatArticleLinkRepository links,
			WechatAccountRepository accounts, WechatCredentialPort credentials,
			WechatArticleSourcePort sources, WechatMediaBytesPort mediaBytes,
			WechatContentAdapterPort adapter, WechatImageCacheRepository imageCache,
			WechatGateway gateway, WechatTokenService tokens, WechatPublicUrlProvider publicUrls,
			WechatImportProcessor importProcessor, WechatProperties properties, Clock clock) {
		this.jobs = jobs;
		this.links = links;
		this.accounts = accounts;
		this.credentials = credentials;
		this.sources = sources;
		this.mediaBytes = mediaBytes;
		this.adapter = adapter;
		this.imageCache = imageCache;
		this.gateway = gateway;
		this.tokens = tokens;
		this.publicUrls = publicUrls;
		this.importProcessor = importProcessor;
		this.properties = properties;
		this.clock = clock;
	}

	public void execute(WechatSyncJob job) {
		try {
			switch (job.operation()) {
				case SYNC_DRAFT -> syncDraft(job);
				case SUBMIT_PUBLICATION -> submitPublication(job);
				case DELETE_DRAFT -> deleteDraft(job);
				case IMPORT_ARTICLE -> importArticle(job);
			}
		} catch (WechatUpstreamException failure) {
			boolean unknown = failure.kind() == WechatUpstreamError.TIMEOUT && writesExternally(job.operation());
			complete(unknown ? job.unknown(failure.kind().errorCode().code(), safeMessage(failure), now())
					: job.fail(failure.kind().errorCode().code(), safeMessage(failure), now()));
		} catch (cn.tripcrm.cms.server.common.error.BusinessException failure) {
			complete(job.fail(failure.errorCode().code(), "导入或同步失败，请检查内容与权限", now()));
		} catch (WechatTransportException failure) {
			boolean unknown = failure.timeout() && writesExternally(job.operation());
			complete(unknown ? job.unknown(WechatErrorCode.WECHAT_UPSTREAM_TIMEOUT.code(),
					"微信接口超时，请在公众号后台确认结果后重试", now())
					: job.fail(WechatErrorCode.WECHAT_UPSTREAM_UNAVAILABLE.code(),
							"微信接口不可用", now()));
		} catch (RuntimeException failure) {
			log.warn("WeChat job {} execution failed: {}", job.id(), failure.getClass().getSimpleName());
			complete(job.fail("EXECUTION_FAILED", "同步执行失败，请稍后重试或联系运维", now()));
		}
	}

	private void syncDraft(WechatSyncJob job) {
		WechatArticleSource source = sources.findPublished(job.siteId(), job.articleId())
				.orElseThrow(() -> new IllegalStateException("published article disappeared before sync"));
		WechatAccount account = accounts.findBySiteId(job.siteId())
				.orElseThrow(() -> new IllegalStateException("wechat account settings disappeared before sync"));
		account.requireEnabled();
		WechatCredential credential = credentials.find(job.siteId())
				.orElseThrow(() -> new IllegalStateException("wechat credential disappeared before sync"));
		WechatAdaptedContent adapted = adapter.adapt(source, account.authorOr(""),
				publicUrls.baseUrl(job.siteId()));
		if (adapted.hasBlockingIssues()) {
			complete(job.fail(adapted.firstBlockingCode(), "内容不满足公众号同步要求", now()));
			return;
		}
		String accessToken = tokens.token(credential);
		WechatArticleLink current = links.findByArticle(job.siteId(), job.articleId()).orElse(null);
		boolean updating = current != null && current.remoteMediaId() != null;
		if (updating) {
			Instant remoteUpdatedAt = gateway.draftUpdatedAt(accessToken, current.remoteMediaId());
			if (current.remoteModified(remoteUpdatedAt) && !job.confirmOverwriteRemote()) {
				complete(job.fail(WechatErrorCode.WECHAT_REMOTE_DRAFT_MODIFIED.code(),
						"公众号草稿已被修改，请确认覆盖后重试", now()));
				return;
			}
		}
		String html = adapted.html();
		int uploads = 0;
		for (WechatImageSlot slot : adapted.images()) {
			if (uploads >= properties.maxImageUploads()) {
				complete(job.fail(WechatErrorCode.WECHAT_CONTENT_INVALID.code(),
						"正文图片数量超过本次同步上限", now()));
				return;
			}
			html = html.replace(slot.placeholder(), contentImageUrl(job.siteId(), slot, accessToken));
			uploads++;
		}
		String coverMediaId = coverMediaId(job.siteId(), source.coverMediaId(), accessToken);
		WechatDraft draft = new WechatDraft(adapted.title(), account.authorOr(""), adapted.digest(), html,
				source.publicUrl(), coverMediaId, account.commentEnabled(), account.onlyFansCanComment());
		String remoteMediaId;
		if (updating) {
			gateway.updateDraft(accessToken, current.remoteMediaId(), draft);
			remoteMediaId = current.remoteMediaId();
		} else {
			remoteMediaId = gateway.createDraft(accessToken, draft);
		}
		Instant remoteUpdatedAt = gateway.draftUpdatedAt(accessToken, remoteMediaId);
		WechatArticleLink base = current == null
				? WechatArticleLink.create(job.siteId(), job.articleId(), now()) : current;
		links.save(base.markDraftSynced(remoteMediaId, source.version(),
				fingerprint(html.getBytes(StandardCharsets.UTF_8)), remoteUpdatedAt, now()));
		complete(job.succeed(remoteMediaId, null, null, null, WechatPublishStatus.NONE, now()));
	}

	private void submitPublication(WechatSyncJob job) {
		WechatArticleLink link = links.findByArticle(job.siteId(), job.articleId())
				.orElseThrow(() -> new IllegalStateException("wechat draft link disappeared before publish"));
		link.requireRemoteMediaId();
		WechatCredential credential = credentials.find(job.siteId())
				.orElseThrow(() -> new IllegalStateException("wechat credential disappeared before publish"));
		String accessToken = tokens.token(credential);
		String publishId = gateway.submitPublication(accessToken, link.remoteMediaId());
		// 提交成功后即便状态查询失败也不能重试 submit（会重复发布），先落 PUBLISHING 再结束任务。
		WechatPublicationResult result;
		try {
			result = gateway.publicationStatus(accessToken, publishId);
		} catch (WechatUpstreamException | WechatTransportException statusFailure) {
			links.save(link.markPublishSubmitted(publishId, now()));
			complete(job.succeed(null, null, null, null, WechatPublishStatus.PUBLISHING, now()));
			return;
		}
		WechatArticleLink updated = link.markPublishSubmitted(publishId, now())
				.markPublishChecked(result.status(), result.articleId(), result.articleUrl(), now());
		links.save(updated);
		complete(job.succeed(null, result.articleId(), result.articleUrl(), null, result.status(), now()));
	}

	private void importArticle(WechatSyncJob job) {
		long articleId = importProcessor.importArticle(job);
		complete(job.succeed(null, null, null, articleId, WechatPublishStatus.NONE, now()));
	}

	private void deleteDraft(WechatSyncJob job) {
		WechatArticleLink link = links.findByArticle(job.siteId(), job.articleId())
				.orElseThrow(() -> new IllegalStateException("wechat draft link disappeared before delete"));
		if (!link.draftDeletable()) {
			complete(job.fail(WechatErrorCode.WECHAT_DRAFT_NOT_FOUND.code(), "当前没有可删除的公众号草稿", now()));
			return;
		}
		WechatCredential credential = credentials.find(job.siteId())
				.orElseThrow(() -> new IllegalStateException("wechat credential disappeared before delete"));
		gateway.deleteDraft(tokens.token(credential), link.remoteMediaId());
		links.save(link.markDraftDeleted(now()));
		complete(job.succeed(null, null, null, null, WechatPublishStatus.NONE, now()));
	}

	private String contentImageUrl(Long siteId, WechatImageSlot slot, String accessToken) {
		WechatMediaBytes media = mediaBytes.read(siteId, slot.mediaId())
				.orElseThrow(() -> new IllegalStateException("body media disappeared before upload"));
		byte[] bytes = media.bytes();
		String hash = fingerprint(bytes);
		return imageCache.findUrl(siteId, slot.mediaId(), hash)
				.orElseGet(() -> {
					String url = gateway.uploadContentImage(accessToken, bytes, media.contentType());
					imageCache.remember(siteId, slot.mediaId(), hash, url);
					return url;
				});
	}

	private String coverMediaId(Long siteId, long mediaId, String accessToken) {
		WechatMediaBytes media = mediaBytes.read(siteId, mediaId)
				.orElseThrow(() -> new IllegalStateException("cover media disappeared before upload"));
		byte[] bytes = media.bytes();
		String hash = fingerprint(bytes);
		return imageCache.findUrl(siteId, mediaId, hash)
				.orElseGet(() -> {
					String id = gateway.uploadCoverMaterial(accessToken, bytes, media.contentType());
					imageCache.remember(siteId, mediaId, hash, id);
					return id;
				});
	}

	private void complete(WechatSyncJob terminal) {
		jobs.complete(terminal);
	}

	private static boolean writesExternally(WechatSyncOperation operation) {
		return operation != WechatSyncOperation.IMPORT_ARTICLE;
	}

	private static String safeMessage(WechatUpstreamException failure) {
		return failure.kind() == WechatUpstreamError.AUTH ? "公众号凭证或 IP 白名单配置有误"
				: failure.kind() == WechatUpstreamError.FREQUENCY ? "公众号接口调用频率或发布配额已达上限"
						: failure.kind() == WechatUpstreamError.TIMEOUT ? "微信接口超时"
								: "公众号接口拒绝了本次请求";
	}

	private Instant now() {
		return Instant.now(clock);
	}

	private static String fingerprint(byte[] bytes) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
			StringBuilder out = new StringBuilder(digest.length * 2);
			for (byte value : digest) {
				out.append(String.format("%02x", value & 0xFF));
			}
			return out.toString();
		} catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("SHA-256 unavailable", impossible);
		}
	}
}
