package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.SiteMembership;
import cn.tripcrm.cms.server.site.domain.SiteMembershipRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SiteMembershipRepositoryAdapter implements SiteMembershipRepository {

	private final SiteMembershipJpaRepository delegate;
	private final SitePersistenceMapper mapper;

	public SiteMembershipRepositoryAdapter(SiteMembershipJpaRepository delegate, SitePersistenceMapper mapper) {
		this.delegate = delegate;
		this.mapper = mapper;
	}

	@Override
	public Optional<SiteMembership> findBySiteAndStaffAccount(Long siteId, Long staffAccountId) {
		return delegate.findBySiteIdAndStaffAccountId(siteId, staffAccountId)
				.map(mapper::toDomain);
	}

	@Override
	public List<SiteMembership> findAllBySite(Long siteId) {
		return delegate.findAllBySiteIdOrderByIdAsc(siteId).stream()
				.map(mapper::toDomain).toList();
	}

	@Override
	public List<SiteMembership> findAllByStaffAccount(Long staffAccountId) {
		return delegate.findAllByStaffAccountIdOrderByIdAsc(staffAccountId).stream()
				.map(mapper::toDomain).toList();
	}

	@Override
	public SiteMembership save(SiteMembership membership) {
		return mapper.toDomain(delegate.saveAndFlush(mapper.toEntity(membership)));
	}

	@Override
	public void delete(SiteMembership membership) {
		delegate.delete(mapper.toEntity(membership));
		delegate.flush();
	}
}
