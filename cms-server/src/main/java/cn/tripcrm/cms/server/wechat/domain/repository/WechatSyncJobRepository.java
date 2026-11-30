package cn.tripcrm.cms.server.wechat.domain.repository;

import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncJobState;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import cn.tripcrm.cms.server.wechat.domain.query.WechatJobPage;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** 出站端口：同步任务的创建、抢占与终局落库。 */
public interface WechatSyncJobRepository {

	WechatSyncJob create(WechatSyncJob job);

	Optional<WechatSyncJob> findById(Long siteId, long jobId);

	Optional<WechatSyncJob> findActive(String dedupeKey);

	/** 同一篇文章任意操作的活动任务；状态面板用它显示 JOB_RUNNING。 */
	Optional<WechatSyncJob> findActiveByArticle(Long siteId, long articleId);

	WechatJobPage findPage(Long siteId, Long articleId, WechatSyncOperation operation,
			WechatSyncJobState state, int page, int size);

	/** 统计某站点自 since（UTC instant）起成功提交的发布次数，用于本地配额记账。 */
	long countSuccessfulPublicationsSince(Long siteId, Instant since);

	/** 原子领取到期任务：状态推进为 RUNNING、attempts +1、写入 lease。 */
	List<WechatSyncJob> claimDue(Instant now, int limit, Duration lease);

	/** 只在仍持有本次 lease 的任务上写终局，避免超时后被接管的旧执行覆盖新结果。 */
	void complete(WechatSyncJob job);
}
