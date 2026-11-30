package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.support.WechatArticleGuard;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** 删除公众号草稿的入口；已发布内容不可通过此路径删除。 */
@Service
public class WechatDraftDeletionService {

	private final WechatArticleGuard guard;
	private final WechatSyncJobRepository jobs;
	private final WechatViewAssembler views;
	private final Clock clock;

	public WechatDraftDeletionService(WechatArticleGuard guard, WechatSyncJobRepository jobs,
			WechatViewAssembler views, Clock clock) {
		this.guard = guard;
		this.jobs = jobs;
		this.views = views;
		this.clock = clock;
	}

	@Transactional
	public WechatJobView delete(String siteCode, long actorId, long articleId, long expectedVersion) {
		WechatArticleGuard.WechatArticleContext context = guard.require(siteCode, actorId, articleId,
				expectedVersion, Permission.WECHAT_SYNC);
		if (context.link() == null || !context.link().draftDeletable()) {
			throw new BusinessException(WechatErrorCode.WECHAT_DRAFT_NOT_FOUND);
		}
		String dedupeKey = guard.dedupeKey(articleId, WechatSyncOperation.DELETE_DRAFT.name());
		guard.requireNoActiveJob(dedupeKey);
		WechatSyncJob job = WechatSyncJob.create(context.site().id(), articleId,
				WechatSyncOperation.DELETE_DRAFT, dedupeKey, actorId, Instant.now(clock));
		return views.job(jobs.create(job));
	}
}
