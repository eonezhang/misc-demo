package cn.tripcrm.cms.server.infrastructure.persistence.site;

import cn.tripcrm.cms.server.domain.site.SiteConfigItem;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigRepository;
import cn.tripcrm.cms.server.domain.site.SiteDomainException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SiteConfigRepositoryAdapter implements SiteConfigRepository {

	private final SiteConfigItemJpaRepository delegate;
	private final SiteConfigValueCodec codec;

	public SiteConfigRepositoryAdapter(SiteConfigItemJpaRepository delegate, SiteConfigValueCodec codec) {
		this.delegate = delegate;
		this.codec = codec;
	}

	@Override
	public Optional<SiteConfigItem> find(Long siteId, SiteConfigKey key) {
		return delegate.findBySiteIdAndConfigKey(siteId, key.code())
				.map(entity -> entity.toDomain(codec));
	}

	@Override
	public List<SiteConfigItem> findAll(Long siteId) {
		return delegate.findAllBySiteIdOrderByConfigKeyAsc(siteId).stream()
				.map(entity -> entity.toDomain(codec))
				.toList();
	}

	@Override
	public SiteConfigItem insert(Long siteId, SiteConfigItem item) {
		int inserted = delegate.insertIfAbsent(siteId, item.key().code(), codec.encode(item.value()),
				item.version(), item.updatedBy(), item.updatedAt());
		if (inserted == 0) {
			throw conflict(siteId, item.key(), 0);
		}
		return item;
	}

	@Override
	public void revise(Long siteId, SiteConfigItem revised, long expectedVersion) {
		int updated = delegate.revise(siteId, revised.key().code(), codec.encode(revised.value()),
				revised.version(), revised.updatedBy(), revised.updatedAt(), expectedVersion);
		if (updated == 0) {
			throw conflict(siteId, revised.key(), expectedVersion);
		}
	}

	private SiteDomainException.ConfigVersionConflict conflict(Long siteId, SiteConfigKey key, long expectedVersion) {
		return delegate.findBySiteIdAndConfigKey(siteId, key.code())
				.map(current -> new SiteDomainException.ConfigVersionConflict(key, expectedVersion, current.version(),
						current.updatedBy()))
				.orElseGet(() -> new SiteDomainException.ConfigVersionConflict(key, expectedVersion, 0, null));
	}
}
