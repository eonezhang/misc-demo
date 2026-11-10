package cn.tripcrm.cms.server.infrastructure.persistence.site;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SiteConfigChangeJpaRepository extends JpaRepository<SiteConfigChangeEntity, Long> {

	List<SiteConfigChangeEntity> findAllBySiteIdOrderByChangedAtDescIdDesc(Long siteId, Pageable pageable);

	long countBySiteId(Long siteId);
}
