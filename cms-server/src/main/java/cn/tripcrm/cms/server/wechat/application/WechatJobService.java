package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatJobPageView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.query.WechatJobPage;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncJobState;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** 任务的只读查询与人工重试；重试永远新建任务，旧任务保持不可变。 */
@Service
public class WechatJobService {

	private final SiteContextAuthorizer authorizer;
	private final WechatSyncJobRepository jobs;
	private final cn.tripcrm.cms.server.wechat.domain.repository.WechatImportRepository imports;
	private final WechatViewAssembler views;
	private final Clock clock;

	public WechatJobService(SiteContextAuthorizer authorizer, WechatSyncJobRepository jobs,
			cn.tripcrm.cms.server.wechat.domain.repository.WechatImportRepository imports,
			WechatViewAssembler views, Clock clock) {
		this.authorizer = authorizer;
		this.jobs = jobs;
		this.imports = imports;
		this.views = views;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public WechatJobPageView page(String siteCode, long actorId, Long articleId,
			WechatSyncOperation operation, WechatSyncJobState state, int page, int size) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.WECHAT_READ);
		WechatJobPage result = jobs.findPage(site.id(), articleId, operation, state, page, size);
		return new WechatJobPageView(result.items().stream().map(views::job).toList(), result.total(),
				result.page(), result.size(), result.totalPages());
	}

	@Transactional(readOnly = true)
	public WechatJobView get(String siteCode, long actorId, long jobId) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.WECHAT_READ);
		return views.job(requireJob(site, jobId));
	}

	@Transactional
	public WechatJobView retry(String siteCode, long actorId, long jobId, boolean confirmUnknownResult,
			boolean confirmOverwriteRemote) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.WECHAT_READ);
		WechatSyncJob original = requireJob(site, jobId);
		authorizer.requirePermission(siteCode, actorId, permissionFor(original.operation()));
		if (original.state() == WechatSyncJobState.UNKNOWN && !confirmUnknownResult) {
			throw new BusinessException(WechatErrorCode.WECHAT_UNKNOWN_RESULT_CONFIRMATION_REQUIRED);
		}
		jobs.findActive(original.dedupeKey()).ifPresent(active -> {
			throw new BusinessException(WechatErrorCode.WECHAT_JOB_ALREADY_RUNNING)
					.withProperty("jobId", active.id());
		});
		// 导入任务超时后文章可能已经建好；重试前必须确认没有产生过导入结果，否则会重复建草稿。
		if (original.operation() == WechatSyncOperation.IMPORT_ARTICLE) {
			imports.findByDedupeKey(original.dedupeKey())
					.filter(record -> record.articleId() != null)
					.ifPresent(record -> {
						throw new BusinessException(WechatErrorCode.WECHAT_ALREADY_IMPORTED,
								record.articleId())
								.withProperty("articleId", record.articleId());
					});
		}
		WechatSyncJob retried = original.retry(actorId, Instant.now(clock), confirmOverwriteRemote);
		return views.job(jobs.create(retried));
	}

	private WechatSyncJob requireJob(Site site, long jobId) {
		return jobs.findById(site.id(), jobId)
				.orElseThrow(() -> new BusinessException(WechatErrorCode.WECHAT_JOB_NOT_FOUND));
	}

	private static Permission permissionFor(WechatSyncOperation operation) {
		return switch (operation) {
			case SUBMIT_PUBLICATION -> Permission.WECHAT_PUBLISH;
			case IMPORT_ARTICLE -> Permission.WECHAT_IMPORT;
			default -> Permission.WECHAT_SYNC;
		};
	}
}
