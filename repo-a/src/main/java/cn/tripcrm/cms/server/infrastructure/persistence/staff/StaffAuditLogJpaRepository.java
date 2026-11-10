package cn.tripcrm.cms.server.infrastructure.persistence.staff;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffAuditLogJpaRepository extends JpaRepository<StaffAuditLogEntity, Long> {
}
