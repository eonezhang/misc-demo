package cn.tripcrm.cms.server.site.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SiteMembershipJpaRepository extends JpaRepository<SiteMembershipEntity, Long> {

	Optional<SiteMembershipEntity> findBySiteIdAndStaffAccountId(Long siteId, Long staffAccountId);

	List<SiteMembershipEntity> findAllBySiteIdOrderByIdAsc(Long siteId);

	List<SiteMembershipEntity> findAllByStaffAccountIdOrderByIdAsc(Long staffAccountId);
}
