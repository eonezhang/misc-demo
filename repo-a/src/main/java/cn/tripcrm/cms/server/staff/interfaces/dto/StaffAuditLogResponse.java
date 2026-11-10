package cn.tripcrm.cms.server.staff.interfaces.dto;

import cn.tripcrm.cms.server.staff.application.StaffAuditLogView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** 留痕的对外形状：事件类型 + 操作人/对象用户名 + 客户端 IP + 时间。 */
@Schema(description = "平台审计日志记录")
public record StaffAuditLogResponse(
		@Schema(description = "审计事件类型（如 LOGIN_SUCCESS, ACCOUNT_CREATE, ROLE_PERMISSIONS_UPDATE 等）", example = "LOGIN_SUCCESS")
		String eventType,
		@Schema(description = "操作人用户名", example = "superadmin")
		String actorUsername,
		@Schema(description = "操作对象用户名（若适用）", example = "editor_wang")
		String subjectUsername,
		@Schema(description = "操作者真实客户端 IP", example = "192.168.1.100")
		String clientIp,
		@Schema(description = "事件明细或变更内容摘要")
		String detail,
		@Schema(description = "事件发生时间 (UTC)")
		Instant occurredAt) {

	public static StaffAuditLogResponse of(StaffAuditLogView view) {
		return new StaffAuditLogResponse(view.eventType().name(), view.actorUsername(), view.subjectUsername(),
				view.clientIp(), view.detail(), view.occurredAt());
	}
}
