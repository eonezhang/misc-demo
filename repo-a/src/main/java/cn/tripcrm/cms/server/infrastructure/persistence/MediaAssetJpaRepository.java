package cn.tripcrm.cms.server.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MediaAssetJpaRepository
		extends JpaRepository<MediaAssetEntity, Long>, JpaSpecificationExecutor<MediaAssetEntity> {
}
