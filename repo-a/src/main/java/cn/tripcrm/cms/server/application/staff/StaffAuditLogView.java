package cn.tripcrm.cms.server.application.staff;

import cn.tripcrm.cms.server.domain.staff.StaffAuditEventType;

import java.time.Instant;

/** 留痕读模型：只给可展示字段，不暴露内部关联方式。 */
public record StaffAuditLogView(StaffAuditEventType eventType, String actorUsername, String subjectUsername,
		String clientIp, String detail, Instant occurredAt) {
}
