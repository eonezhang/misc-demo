package cn.tripcrm.cms.server.staff.infrastructure.persistence;

import cn.tripcrm.cms.server.staff.domain.StaffAuditEventType;
import cn.tripcrm.cms.server.staff.domain.StaffAuditLog;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** staff_audit_log 表的形状（V5 是唯一权威）。 */
@Entity
@Table(name = "staff_audit_log")
public class StaffAuditLogEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(name = "event_type", nullable = false, length = 32)
	private StaffAuditEventType eventType;

	@Column(name = "actor_staff_account_id")
	private Long actorStaffAccountId;

	@Column(name = "actor_username", length = 64)
	private String actorUsername;

	@Column(name = "subject_staff_account_id")
	private Long subjectStaffAccountId;

	@Column(name = "subject_username", length = 64)
	private String subjectUsername;

	@Column(name = "client_ip", length = 64)
	private String clientIp;

	@Column(length = 500)
	private String detail;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	protected StaffAuditLogEntity() {
	}

	static StaffAuditLogEntity from(StaffAuditLog log) {
		StaffAuditLogEntity entity = new StaffAuditLogEntity();
		entity.id = log.id();
		entity.eventType = log.eventType();
		entity.actorStaffAccountId = log.actorStaffAccountId();
		entity.actorUsername = log.actorUsername();
		entity.subjectStaffAccountId = log.subjectStaffAccountId();
		entity.subjectUsername = log.subjectUsername();
		entity.clientIp = log.clientIp();
		entity.detail = log.detail();
		entity.occurredAt = log.occurredAt();
		return entity;
	}

	StaffAuditLog toDomain() {
		return new StaffAuditLog(id, eventType, actorStaffAccountId, actorUsername, subjectStaffAccountId,
				subjectUsername, clientIp, detail, occurredAt);
	}
}
