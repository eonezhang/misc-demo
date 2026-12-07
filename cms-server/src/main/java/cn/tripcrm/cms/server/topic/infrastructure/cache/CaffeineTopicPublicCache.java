package cn.tripcrm.cms.server.topic.infrastructure.cache;

import cn.tripcrm.cms.server.common.cache.ConfigurationCacheProperties;
import cn.tripcrm.cms.server.topic.application.TopicPublicCache;
import cn.tripcrm.cms.server.topic.domain.PublishedTopicVersion;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.function.Supplier;

@Component
public class CaffeineTopicPublicCache implements TopicPublicCache {
	private final Cache<Key, PublishedTopicVersion> entries;
	public CaffeineTopicPublicCache(ConfigurationCacheProperties properties) {
		entries = Caffeine.newBuilder().expireAfterWrite(properties.configurationTtl()).maximumSize(10_000).build();
	}
	@Override public PublishedTopicVersion read(Long siteId, String slug, Supplier<PublishedTopicVersion> loader) {
		return entries.get(new Key(siteId, slug), key -> loader.get());
	}
	@Override public void invalidate(Long siteId, String slug) {
		if (siteId == null || slug == null) return;
		Key key = new Key(siteId, slug);
		entries.invalidate(key);
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override public void afterCommit() { entries.invalidate(key); }
			});
		}
	}
	/** 对应运维与分布式失效语义中的 site:{siteId}:topic:{slug}。 */
	private record Key(Long siteId, String slug) {}
}
