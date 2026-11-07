package cn.tripcrm.cms.server.application.cache;

import java.util.function.Supplier;

/**
 * 配置类数据的进程内短 TTL 缓存端口（spec §运行时：Caffeine、TTL 60 秒、写时本地失效）。
 * 只承载"读多写少"的数据：站点配置、栏目树、标签词表与首页版式；文章正文与详情响应永不进入这里，
 * 因为正文读取必须每次计数。
 *
 * <p>每个缓存项都以"站点 + 区域"作键，因此两个站点的同名配置不会互相串。写入方在本地失效，
 * 多实例下其他实例最多陈旧一个 TTL——这是 spec 明确接受的取舍。
 */
public interface ConfigurationCache {

	/** 缓存区域。区域之间互不覆盖，失效一个区域不会连带清掉另一个。 */
	enum Region {
		SITE_CONFIG,
		COLUMN_TREE,
		TAG_CATALOG,
		HOMEPAGE_LAYOUT
	}

	/** 命中直接返回；未命中时调用 loader 取值并放入缓存。loader 不得返回 null。 */
	<T> T read(Region region, Long siteId, Supplier<T> loader);

	/**
	 * 本地立即失效；若当前事务仍在进行，再登记一次提交后失效，
	 * 避免"写入后、提交前"的并发读把旧值重新放进缓存。
	 */
	void invalidate(Region region, Long siteId);
}
