package cn.tripcrm.cms.server.domain.homepage;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 出站端口：每个站点至多一套版式。写入带期望版本，落库时由条件更新裁定并发；
 * 每次写入都追加一条只增不改的配置留痕（旧版式/新版式/操作人/时间）。
 */
public interface HomepageLayoutRepository {

	Optional<HomepageLayout> findBySite(Long siteId);

	HomepageLayout insert(HomepageLayout layout);

	HomepageLayout revise(HomepageLayout layout, long expectedVersion);

	void appendChange(Long siteId, List<HomepageModule> before, List<HomepageModule> after, long actorId,
			Instant changedAt);
}
