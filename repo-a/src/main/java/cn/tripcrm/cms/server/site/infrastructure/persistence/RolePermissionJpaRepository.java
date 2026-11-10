package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.site.domain.SiteRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RolePermissionJpaRepository extends JpaRepository<RolePermissionEntity, Long> {

	List<RolePermissionEntity> findByRole(SiteRole role);

	void deleteByRole(SiteRole role);
}
