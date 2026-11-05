package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class StaffAccountRepositoryAdapter implements StaffAccountRepository {

	private final StaffAccountJpaRepository delegate;

	public StaffAccountRepositoryAdapter(StaffAccountJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public boolean existsWithPlatformRole(PlatformRole role) {
		return delegate.existsByPlatformRole(role);
	}

	@Override
	public Optional<StaffAccount> findByUsername(String username) {
		return delegate.findByUsername(username).map(StaffAccountEntity::toDomain);
	}

	@Override
	public StaffAccount save(StaffAccount account) {
		return delegate.save(StaffAccountEntity.from(account)).toDomain();
	}
}
