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

	public SiteConfigChangeRepositoryAdapter(SiteConfigChangeJpaRepository delegate, SiteConfigValueCodec codec) {
		this.delegate = delegate;
		this.codec = codec;
	}

	@Override
	public SiteConfigChange append(Long siteId, SiteConfigChange change) {
		delegate.saveAndFlush(SiteConfigChangeEntity.from(siteId, change,
				change.oldValue() == null ? null : codec.encode(change.oldValue()),
				codec.encode(change.newValue())));
		return change;
	}

	@Override
	public List<SiteConfigChange> findPage(Long siteId, int page, int size) {
		return delegate.findAllBySiteIdOrderByChangedAtDescIdDesc(siteId, PageRequest.of(page, size)).stream()
				.map(entity -> entity.toDomain(codec))
				.toList();
	}

	@Override
	public long count(Long siteId) {
		return delegate.countBySiteId(siteId);
	}
}
