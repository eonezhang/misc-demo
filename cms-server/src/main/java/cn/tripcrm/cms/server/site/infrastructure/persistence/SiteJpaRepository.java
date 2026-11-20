package cn.tripcrm.cms.server.site.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SiteJpaRepository extends JpaRepository<SiteEntity, Long> {

	Optional<SiteEntity> findBySiteCode(String siteCode);
}
