package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.SiteConfigChange;
import cn.tripcrm.cms.server.site.domain.SiteConfigChangeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SiteConfigChangeRepositoryAdapter implements SiteConfigChangeRepository {

	private final SiteConfigChangeJpaRepository delegate;
	private final SiteConfigValueCodec codec;
	private final SitePersistenceMapper mapper;

	public SiteConfigChangeRepositoryAdapter(SiteConfigChangeJpaRepository delegate, SiteConfigValueCodec codec,
			SitePersistenceMapper mapper) {
		this.delegate = delegate;
		this.codec = codec;
		this.mapper = mapper;
	}

	@Override
	public SiteConfigChange append(Long siteId, SiteConfigChange change) {
		delegate.saveAndFlush(mapper.toChangeEntity(siteId, change, codec));
		return change;
	}

	@Override
	public List<SiteConfigChange> findPage(Long siteId, int page, int size) {
		return delegate.findAllBySiteIdOrderByChangedAtDescIdDesc(siteId, PageRequest.of(page, size)).stream()
				.map(entity -> mapper.toConfigChange(entity, codec))
				.toList();
	}

	@Override
	public long count(Long siteId) {
		return delegate.countBySiteId(siteId);
	}
}
