package cn.tripcrm.cms.server.staff.application;

import cn.tripcrm.cms.server.staff.domain.StaffAuditLog;
import cn.tripcrm.cms.server.staff.domain.StaffAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 平台审计查询：跨账号、跨站点，仅 SUPER_ADMIN 可达（URL 层把关）。 */
@Service
public class StaffAuditLogQuery {

	private final StaffAuditLogRepository logs;

	public StaffAuditLogQuery(StaffAuditLogRepository logs) {
		this.logs = logs;
	}

	@Transactional(readOnly = true)
	public StaffAuditLogPage findPage(int page, int size) {
		List<StaffAuditLogView> views = logs.findPage(page, size).stream()
				.map(StaffAuditLogQuery::viewOf)
				.toList();
		return new StaffAuditLogPage(views, logs.count());
	}

	private static StaffAuditLogView viewOf(StaffAuditLog log) {
		return new StaffAuditLogView(log.eventType(), log.actorUsername(), log.subjectUsername(),
				log.clientIp(), log.detail(), log.occurredAt());
	}
}
