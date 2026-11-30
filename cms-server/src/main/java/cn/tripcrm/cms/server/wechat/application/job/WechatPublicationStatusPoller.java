package cn.tripcrm.cms.server.wechat.application.job;

import cn.tripcrm.cms.server.wechat.application.port.WechatCredentialPort;
import cn.tripcrm.cms.server.wechat.application.config.WechatProperties;
import cn.tripcrm.cms.server.wechat.application.error.WechatTransportException;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamException;
import cn.tripcrm.cms.server.wechat.application.WechatTokenService;

import cn.tripcrm.cms.server.common.concurrent.BoundedFanOut;
import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatAccountRepository;
import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatArticleLinkRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.port.WechatGateway;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublicationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Semaphore;

/**
 * 发布结果回查：freepublish/submit 是异步的，提交任务结束时通常只能拿到 PUBLISHING。
 * 这里按站点聚合待回查文章，复用 token 与有界扇出，逐篇回填最终状态；
 * 查询失败只推进 checked_at，不改写状态，下一轮继续。
 */
@Service
public class WechatPublicationStatusPoller {

	private static final Logger log = LoggerFactory.getLogger(WechatPublicationStatusPoller.class);

	private final WechatArticleLinkRepository links;
	private final WechatAccountRepository accounts;
	private final WechatCredentialPort credentials;
	private final WechatTokenService tokens;
	private final WechatGateway gateway;
	private final WechatProperties properties;
	private final Clock clock;

	public WechatPublicationStatusPoller(WechatArticleLinkRepository links,
			WechatAccountRepository accounts, WechatCredentialPort credentials, WechatTokenService tokens,
			WechatGateway gateway, WechatProperties properties, Clock clock) {
		this.links = links;
		this.accounts = accounts;
		this.credentials = credentials;
		this.tokens = tokens;
		this.gateway = gateway;
		this.properties = properties;
		this.clock = clock;
	}

	public int pollDue() {
		List<WechatArticleLink> publishing = links.findPublishing(properties.publishStatusBatchSize());
		if (publishing.isEmpty()) {
			return 0;
		}
		Map<Long, List<WechatArticleLink>> bySite = publishing.stream()
				.collect(java.util.stream.Collectors.groupingBy(WechatArticleLink::siteId,
						LinkedHashMap::new, java.util.stream.Collectors.toList()));
		List<Callable<Integer>> tasks = bySite.entrySet().stream()
				.map(entry -> (Callable<Integer>) () -> pollSite(entry.getKey(), entry.getValue()))
				.toList();
		Duration timeout = properties.requestTimeout().multipliedBy(3).plusSeconds(5);
		try {
			List<BoundedFanOut.Outcome<Integer>> outcomes = BoundedFanOut.runAll(
					"wechat-publish-status", tasks, timeout,
					new Semaphore(properties.publishStatusConcurrency()));
			int checked = 0;
			for (BoundedFanOut.Outcome<Integer> outcome : outcomes) {
				switch (outcome) {
					case BoundedFanOut.Outcome.Succeeded<Integer> success -> checked += success.value();
					case BoundedFanOut.Outcome.Failed<Integer> failure -> log.warn(
							"WeChat publication status wave failed: {}",
							failure.cause().getClass().getSimpleName());
					case BoundedFanOut.Outcome.TimedOut<Integer> _ -> log.warn(
							"WeChat publication status wave timed out; remaining links will be retried");
				}
			}
			return checked;
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("wechat publication status polling interrupted", interrupted);
		}
	}

	private int pollSite(Long siteId, List<WechatArticleLink> publishing) {
		WechatAccount account = accounts.findBySiteId(siteId)
				.orElseGet(() -> WechatAccount.create(siteId, now()));
		if (!account.enabled()) {
			return 0;
		}
		Optional<WechatCredential> credential = credentials.find(siteId);
		if (credential.isEmpty()) {
			return 0;
		}
		String accessToken;
		try {
			accessToken = tokens.token(credential.get());
		} catch (WechatUpstreamException | WechatTransportException failure) {
			log.warn("WeChat token unavailable while checking publication status for site {}", siteId);
			return 0;
		}
		int checked = 0;
		for (WechatArticleLink link : publishing) {
			if (link.publishId() == null) {
				continue;
			}
			try {
				WechatPublicationResult result = gateway.publicationStatus(accessToken, link.publishId());
				links.savePublicationCheck(link.markPublishChecked(result.status(), result.articleId(),
						result.articleUrl(), now()));
				checked++;
			} catch (WechatUpstreamException | WechatTransportException failure) {
				log.warn("WeChat publication status check failed for article {}: {}", link.articleId(),
						failure.getClass().getSimpleName());
				links.savePublicationCheck(link.markPublishChecked(link.publishStatus(), null, null, now()));
			} catch (RuntimeException failure) {
				log.warn("WeChat publication status check failed for article {}: {}", link.articleId(),
						failure.getClass().getSimpleName());
				links.savePublicationCheck(link.markPublishChecked(link.publishStatus(), null, null, now()));
			}
		}
		return checked;
	}

	private Instant now() {
		return Instant.now(clock);
	}
}
