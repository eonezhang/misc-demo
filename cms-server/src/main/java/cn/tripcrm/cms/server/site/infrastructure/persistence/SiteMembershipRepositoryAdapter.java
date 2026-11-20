package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.SiteMembership;
import cn.tripcrm.cms.server.site.domain.SiteMembershipRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SiteMembershipRepositoryAdapter implements SiteMembershipRepository {

	private final SiteMembershipJpaRepository delegate;

	public SiteMembershipRepositoryAdapter(SiteMembershipJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public Optional<SiteMembership> findBySiteAndStaffAccount(Long siteId, Long staffAccountId) {
		return delegate.findBySiteIdAndStaffAccountId(siteId, staffAccountId)
				.map(SiteMembershipEntity::toDomain);
	}

	@Override
	public List<SiteMembership> findAllBySite(Long siteId) {
		return delegate.findAllBySiteIdOrderByIdAsc(siteId).stream()
				.map(SiteMembershipEntity::toDomain).toList();
	}

	@Override
	public List<SiteMembership> findAllByStaffAccount(Long staffAccountId) {
		return delegate.findAllByStaffAccountIdOrderByIdAsc(staffAccountId).stream()
				.map(SiteMembershipEntity::toDomain).toList();
	}

	@Override
	public SiteMembership save(SiteMembership membership) {
		return delegate.saveAndFlush(SiteMembershipEntity.from(membership)).toDomain();
	}

	@Override
	public void delete(SiteMembership membership) {
		delegate.delete(SiteMembershipEntity.from(membership));
		delegate.flush();
	}
}
