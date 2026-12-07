package cn.tripcrm.cms.server.article.domain.repository;

import cn.tripcrm.cms.server.article.domain.value.DueScheduledPublication;
import java.time.Instant;
import java.util.List;

/**
 * 出站端口：到期的预约发布。取用必须带着行锁并跳过已被别的实例锁住的行（ADR-0006），
 * 因此同一份预约在多实例并发轮询时只会被一个实例处理一次。
 */
public interface ScheduledPublicationRepository {

	/**
	 * 原子地取走所有 publish_at <= now 的预约：返回的文章仍需由调用方加载并按领域规则处理；
	 * 行锁保持到当前事务结束，其他轮询实例会跳过它们而不是重复发布。
	 */
	List<DueScheduledPublication> claimDue(Instant now);
}
