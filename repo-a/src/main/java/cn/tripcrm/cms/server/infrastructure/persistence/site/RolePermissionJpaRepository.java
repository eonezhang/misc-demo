package cn.tripcrm.cms.server.infrastructure.persistence.site;

import cn.tripcrm.cms.server.domain.site.SiteRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RolePermissionJpaRepository extends JpaRepository<RolePermissionEntity, Long> {

	List<RolePermissionEntity> findByRole(SiteRole role);

	void deleteByRole(SiteRole role);
}
