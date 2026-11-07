package cn.tripcrm.cms.server.infrastructure.cache;

import cn.tripcrm.cms.server.application.cache.ConfigurationCache;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Caffeine 实现的配置类缓存。一个进程一个缓存，键是（区域，站点 id）；
 * TTL 由 {@code cms.cache.configuration-ttl} 注入（默认 60 秒，运维参数不进站点配置）。
 */
@Component
public class CaffeineConfigurationCache implements ConfigurationCache {

	private final Cache<CacheKey, Object> entries;

	public CaffeineConfigurationCache(@Value("${cms.cache.configuration-ttl:60s}") Duration ttl) {
		this.entries = Caffeine.newBuilder()
				.expireAfterWrite(ttl)
				// 站点数量有限，每个站点只有四个区域；这个上界只是防御无界增长。
				.maximumSize(10_000)
				.build();
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> T read(Region region, Long siteId, Supplier<T> loader) {
		Object value = entries.get(new CacheKey(region, siteId), key -> loader.get());
		return (T) value;
	}

	@Override
	public void invalidate(Region region, Long siteId) {
		CacheKey key = new CacheKey(region, siteId);
		entries.invalidate(key);
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					entries.invalidate(key);
				}
			});
		}
	}

	private record CacheKey(Region region, Long siteId) {
	}
}
