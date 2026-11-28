package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigRepository;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SiteConfigRepositoryAdapter implements SiteConfigRepository {

	private final SiteConfigItemJpaRepository delegate;
	private final SiteConfigValueCodec codec;
	private final SitePersistenceMapper mapper;

	public SiteConfigRepositoryAdapter(SiteConfigItemJpaRepository delegate, SiteConfigValueCodec codec,
			SitePersistenceMapper mapper) {
		this.delegate = delegate;
		this.codec = codec;
		this.mapper = mapper;
	}

	@Override
	public Optional<SiteConfigItem> find(Long siteId, SiteConfigKey key) {
		return delegate.findBySiteIdAndConfigKey(siteId, key.code())
				.map(entity -> mapper.toConfigItem(entity, codec));
	}

	@Override
	public List<SiteConfigItem> findAll(Long siteId) {
		return delegate.findAllBySiteIdOrderByConfigKeyAsc(siteId).stream()
				.map(entity -> mapper.toConfigItem(entity, codec))
				.toList();
	}

	@Override
	public SiteConfigItem insert(Long siteId, SiteConfigItem item) {
		int inserted = delegate.insertIfAbsent(siteId, item.key().code(), codec.encode(item.value()),
				item.version(), item.updatedBy(), item.updatedAt());
		if (inserted == 0) {
			throw conflict(siteId, item.key());
		}
		return item;
	}

	@Override
	public void revise(Long siteId, SiteConfigItem revised, long expectedVersion) {
		int updated = delegate.revise(siteId, revised.key().code(), codec.encode(revised.value()),
				revised.version(), revised.updatedBy(), revised.updatedAt(), expectedVersion);
		if (updated == 0) {
			throw conflict(siteId, revised.key());
		}
	}

	private BusinessException conflict(Long siteId, SiteConfigKey key) {
		return delegate.findBySiteIdAndConfigKey(siteId, key.code())
				.map(current -> new BusinessException(SiteErrorCode.CONFIG_VERSION_CONFLICT,
						key.code(), current.getVersion(), current.getUpdatedBy()))
				.orElseGet(() -> new BusinessException(SiteErrorCode.CONFIG_VERSION_CONFLICT,
						key.code(), 0L, null));
	}
}
