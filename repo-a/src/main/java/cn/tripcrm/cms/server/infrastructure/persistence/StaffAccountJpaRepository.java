package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaffAccountJpaRepository extends JpaRepository<StaffAccount, Long> {

	boolean existsByPlatformRole(PlatformRole platformRole);

	Optional<StaffAccount> findByUsername(String username);
}
