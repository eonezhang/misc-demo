package cn.tripcrm.cms.server.staff.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffAuditLogJpaRepository extends JpaRepository<StaffAuditLogEntity, Long> {
}
