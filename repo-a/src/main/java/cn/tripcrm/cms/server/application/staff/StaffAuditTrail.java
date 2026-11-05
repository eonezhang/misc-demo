package cn.tripcrm.cms.server.application.staff;

import cn.tripcrm.cms.server.domain.staff.StaffAuditEventType;
import cn.tripcrm.cms.server.domain.staff.StaffAuditLog;
import cn.tripcrm.cms.server.domain.staff.StaffAuditLogRepository;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/** 账号与登录留痕的唯一写入口：不记录密码、散列或请求体。 */
@Service
public class StaffAuditTrail {

	private final StaffAuditLogRepository logs;
	private final Clock clock;

	public StaffAuditTrail(StaffAuditLogRepository logs, Clock clock) {
		this.logs = logs;
		this.clock = clock;
	}

	public void record(StaffAuditEventType eventType, StaffAccount actor, Long subjectId, String subjectUsername,
			String clientIp) {
		record(eventType, actor, subjectId, subjectUsername, clientIp, null);
	}

	public void record(StaffAuditEventType eventType, StaffAccount actor, Long subjectId, String subjectUsername,
			String clientIp, String detail) {
		logs.append(new StaffAuditLog(null, eventType,
				actor == null ? null : actor.id(),
				actor == null ? null : actor.username(),
				subjectId, subjectUsername, clientIp, detail, Instant.now(clock)));
	}
}
