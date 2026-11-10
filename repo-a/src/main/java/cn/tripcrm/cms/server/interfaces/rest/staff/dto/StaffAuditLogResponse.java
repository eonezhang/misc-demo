package cn.tripcrm.cms.server.interfaces.rest.staff.dto;

import cn.tripcrm.cms.server.application.staff.StaffAuditLogView;

import java.time.Instant;

/** 留痕的对外形状：事件类型 + 操作人/对象用户名 + 客户端 IP + 时间。 */
public record StaffAuditLogResponse(String eventType, String actorUsername, String subjectUsername,
		String clientIp, String detail, Instant occurredAt) {

	public static StaffAuditLogResponse of(StaffAuditLogView view) {
		return new StaffAuditLogResponse(view.eventType().name(), view.actorUsername(), view.subjectUsername(),
				view.clientIp(), view.detail(), view.occurredAt());
	}
}
