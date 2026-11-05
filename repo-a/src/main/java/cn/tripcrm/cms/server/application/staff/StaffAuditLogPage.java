package cn.tripcrm.cms.server.application.staff;

import java.util.List;

/** 留痕的一页与总数：分页信封由 HTTP 层拼。 */
public record StaffAuditLogPage(List<StaffAuditLogView> items, long total) {
}
