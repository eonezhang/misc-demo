package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaffAccountJpaRepository extends JpaRepository<StaffAccountEntity, Long> {

	boolean existsByPlatformRole(PlatformRole platformRole);

	Optional<StaffAccountEntity> findByUsername(String username);
}
