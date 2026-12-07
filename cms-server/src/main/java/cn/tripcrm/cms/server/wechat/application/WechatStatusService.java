package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatArticleStatusView;
import cn.tripcrm.cms.server.wechat.application.port.WechatArticleSourcePort;
import cn.tripcrm.cms.server.wechat.application.port.WechatCredentialPort;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;

import cn.tripcrm.cms.server.article.application.write.ArticleAdministration;
import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatAccountRepository;
import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatArticleLinkRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** 文章维度的公众号状态读服务；文章读权限沿用文章模块，不在本模块重新定义。 */
@Service
public class WechatStatusService {

	private final SiteContextAuthorizer authorizer;
	private final ArticleAdministration articles;
	private final WechatAccountRepository accounts;
	private final WechatArticleLinkRepository links;
	private final WechatArticleSourcePort sources;
	private final WechatSyncJobRepository jobs;
	private final WechatCredentialPort credentials;
	private final WechatQuotaService quotas;
	private final WechatViewAssembler views;
	private final Clock clock;

	public WechatStatusService(SiteContextAuthorizer authorizer, ArticleAdministration articles,
			WechatAccountRepository accounts, WechatArticleLinkRepository links,
			WechatArticleSourcePort sources, WechatSyncJobRepository jobs, WechatCredentialPort credentials,
			WechatQuotaService quotas, WechatViewAssembler views, Clock clock) {
		this.authorizer = authorizer;
		this.articles = articles;
		this.accounts = accounts;
		this.links = links;
		this.sources = sources;
		this.jobs = jobs;
		this.credentials = credentials;
		this.quotas = quotas;
		this.views = views;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public WechatArticleStatusView status(String siteCode, long actorId, long articleId) {
		Site site = authorizer.requireMember(siteCode, actorId);
		ArticleSnapshot snapshot = articles.get(siteCode, actorId, articleId);
		WechatArticleSource source = sources.findPublished(site.id(), articleId)
				.orElseGet(() -> placeholder(site.id(), snapshot));
		WechatAccount account = accounts.findBySiteId(site.id()).orElseGet(() ->
				WechatAccount.create(site.id(), Instant.now(clock)));
		WechatArticleLink link = links.findByArticle(site.id(), articleId).orElse(null);
		WechatSyncJob activeJob = jobs.findActiveByArticle(site.id(), articleId).orElse(null);
		return views.status(source, account, credentials.find(site.id()), link, activeJob,
				quotas.quota(site.id()));
	}

	private static WechatArticleSource placeholder(Long siteId, ArticleSnapshot snapshot) {
		return new WechatArticleSource(siteId, snapshot.id(), snapshot.version(), 0L, null,
				snapshot.title(), snapshot.summary(), snapshot.bodyHtml(), snapshot.coverMediaId(),
				snapshot.accessPolicy(), null);
	}
}
