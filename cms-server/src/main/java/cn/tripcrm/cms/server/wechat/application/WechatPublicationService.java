package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatPublicationCommand;
import cn.tripcrm.cms.server.wechat.application.support.WechatArticleGuard;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublishQuota;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** 发布提交入口：不可撤销动作，需要显式确认、草稿对齐与配额预检。 */
@Service
public class WechatPublicationService {

	private final WechatArticleGuard guard;
	private final WechatQuotaService quotas;
	private final WechatSyncJobRepository jobs;
	private final WechatViewAssembler views;
	private final Clock clock;

	public WechatPublicationService(WechatArticleGuard guard, WechatQuotaService quotas,
			WechatSyncJobRepository jobs, WechatViewAssembler views, Clock clock) {
		this.guard = guard;
		this.quotas = quotas;
		this.jobs = jobs;
		this.views = views;
		this.clock = clock;
	}

	@Transactional
	public WechatJobView submit(String siteCode, long actorId, long articleId,
			WechatPublicationCommand command) {
		if (!command.confirmIrreversible()) {
			throw BusinessException.invalidField(WechatErrorCode.INVALID_WECHAT_REQUEST,
					"confirmIrreversible", "WECHAT_IRREVERSIBLE_CONFIRMATION_REQUIRED");
		}
		WechatArticleGuard.WechatArticleContext context = guard.require(siteCode, actorId, articleId,
				command.expectedVersion(), Permission.WECHAT_PUBLISH);
		WechatArticleLink link = context.link();
		if (link == null) {
			throw new BusinessException(WechatErrorCode.WECHAT_DRAFT_NOT_FOUND);
		}
		if (link.publishStatus().published() || link.publishStatus().pending()) {
			throw new BusinessException(WechatErrorCode.WECHAT_ALREADY_PUBLISHED);
		}
		link.requireSyncedVersion(command.expectedVersion());
		WechatPublishQuota quota = quotas.quota(context.site().id());
		quota.requireAvailable();
		String dedupeKey = guard.dedupeKey(articleId, WechatSyncOperation.SUBMIT_PUBLICATION.name());
		guard.requireNoActiveJob(dedupeKey);
		WechatSyncJob job = WechatSyncJob.create(context.site().id(), articleId,
				WechatSyncOperation.SUBMIT_PUBLICATION, dedupeKey, actorId, Instant.now(clock));
		return views.job(jobs.create(job));
	}
}
