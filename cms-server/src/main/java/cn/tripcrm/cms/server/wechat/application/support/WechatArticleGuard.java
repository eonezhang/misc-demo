package cn.tripcrm.cms.server.wechat.application.support;

import cn.tripcrm.cms.server.wechat.application.port.WechatArticleSourcePort;
import cn.tripcrm.cms.server.wechat.application.port.WechatCredentialPort;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatAccountRepository;
import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatArticleLinkRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * 所有出站动作共用的前置守卫：权限、账号状态、凭证、文章版本与任务唯一性集中在这里，
 * 避免每个应用服务各写一遍且规则逐渐漂移。
 */
@Component
public class WechatArticleGuard {

	private final SiteContextAuthorizer authorizer;
	private final WechatAccountRepository accounts;
	private final WechatArticleLinkRepository links;
	private final WechatCredentialPort credentials;
	private final WechatArticleSourcePort sources;
	private final WechatSyncJobRepository jobs;
	private final Clock clock;

	public WechatArticleGuard(SiteContextAuthorizer authorizer, WechatAccountRepository accounts,
			WechatArticleLinkRepository links, WechatCredentialPort credentials,
			WechatArticleSourcePort sources, WechatSyncJobRepository jobs, Clock clock) {
		this.authorizer = authorizer;
		this.accounts = accounts;
		this.links = links;
		this.credentials = credentials;
		this.sources = sources;
		this.jobs = jobs;
		this.clock = clock;
	}

	public WechatArticleContext require(String siteCode, long actorId, long articleId, long expectedVersion,
			Permission permission) {
		Site site = authorizer.requirePermission(siteCode, actorId, permission);
		WechatAccount account = accounts.findBySiteId(site.id()).orElseGet(() ->
				WechatAccount.create(site.id(), Instant.now(clock)));
		account.requireEnabled();
		WechatCredential credential = credentials.find(site.id())
				.orElseThrow(() -> new BusinessException(WechatErrorCode.WECHAT_ACCOUNT_NOT_CONFIGURED));
		WechatArticleSource source = sources.findPublished(site.id(), articleId)
				.orElseThrow(() -> new BusinessException(WechatErrorCode.WECHAT_ARTICLE_NOT_PUBLISHED));
		source.requireVersion(expectedVersion);
		WechatArticleLink link = links.findByArticle(site.id(), articleId).orElse(null);
		return new WechatArticleContext(site, account, credential, source, link);
	}

	/** 不需要具体文章的出站动作（如导入）共用的账号前置校验。 */
	public WechatArticleContext requireAccount(String siteCode, long actorId, Permission permission) {
		Site site = authorizer.requirePermission(siteCode, actorId, permission);
		WechatAccount account = accounts.findBySiteId(site.id()).orElseGet(() ->
				WechatAccount.create(site.id(), Instant.now(clock)));
		account.requireEnabled();
		WechatCredential credential = credentials.find(site.id())
				.orElseThrow(() -> new BusinessException(WechatErrorCode.WECHAT_ACCOUNT_NOT_CONFIGURED));
		return new WechatArticleContext(site, account, credential, null, null);
	}

	public void requireNoActiveJob(String dedupeKey) {
		jobs.findActive(dedupeKey).ifPresent(job -> {
			throw new BusinessException(WechatErrorCode.WECHAT_JOB_ALREADY_RUNNING)
					.withProperty("jobId", job.id());
		});
	}

	public String dedupeKey(long articleId, String operation) {
		return "article:" + articleId + ":" + operation;
	}

	/** 权限、账号、凭证、文章内容与版本都已校验的上下文。 */
	public record WechatArticleContext(Site site, WechatAccount account, WechatCredential credential,
			WechatArticleSource source, WechatArticleLink link) {
	}
}
