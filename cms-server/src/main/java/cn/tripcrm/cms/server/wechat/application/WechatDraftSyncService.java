package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatDraftSyncCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.port.WechatMediaBytesPort;
import cn.tripcrm.cms.server.wechat.application.support.WechatArticleGuard;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** 创建草稿同步任务的入口：所有同步校验在事务内完成，微信调用留给后台执行器。 */
@Service
public class WechatDraftSyncService {

	private final WechatArticleGuard guard;
	private final WechatMediaBytesPort mediaBytes;
	private final WechatSyncJobRepository jobs;
	private final WechatViewAssembler views;
	private final Clock clock;

	public WechatDraftSyncService(WechatArticleGuard guard, WechatMediaBytesPort mediaBytes,
			WechatSyncJobRepository jobs, WechatViewAssembler views, Clock clock) {
		this.guard = guard;
		this.mediaBytes = mediaBytes;
		this.jobs = jobs;
		this.views = views;
		this.clock = clock;
	}

	@Transactional
	public WechatJobView start(String siteCode, long actorId, long articleId, WechatDraftSyncCommand command) {
		WechatArticleGuard.WechatArticleContext context = guard.require(siteCode, actorId, articleId,
				command.expectedVersion(), Permission.WECHAT_SYNC);
		if (context.link() != null && context.link().publicationPending()) {
			throw new BusinessException(WechatErrorCode.WECHAT_PUBLICATION_PENDING);
		}
		WechatArticleSource source = command.coverMediaId() == null
				? context.source()
				: context.source().withCoverMediaId(command.coverMediaId());
		source.requirePublishable();
		if (mediaBytes.read(context.site().id(), source.coverMediaId()).isEmpty()) {
			throw BusinessException.invalidField(WechatErrorCode.INVALID_WECHAT_REQUEST,
					"coverMediaId", "WECHAT_COVER_INVALID");
		}
		String dedupeKey = guard.dedupeKey(articleId, WechatSyncOperation.SYNC_DRAFT.name());
		guard.requireNoActiveJob(dedupeKey);
		WechatSyncJob job = WechatSyncJob.create(context.site().id(), articleId,
				WechatSyncOperation.SYNC_DRAFT, dedupeKey, command.confirmOverwriteRemote(), actorId,
				Instant.now(clock));
		return views.job(jobs.create(job));
	}
}
