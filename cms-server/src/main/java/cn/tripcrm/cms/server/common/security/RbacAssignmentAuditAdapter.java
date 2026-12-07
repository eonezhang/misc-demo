package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.rbac.application.port.AssignmentAudit;
import cn.tripcrm.cms.server.staff.application.StaffAuditTrail;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffAuditEventType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

@Component
public class RbacAssignmentAuditAdapter implements AssignmentAudit {

	private final StaffAccountRepository accounts;
	private final StaffAuditTrail audit;
	private final ObjectMapper objectMapper;

	public RbacAssignmentAuditAdapter(StaffAccountRepository accounts, StaffAuditTrail audit, ObjectMapper objectMapper) {
		this.accounts = accounts;
		this.audit = audit;
		this.objectMapper = objectMapper;
	}

	@Override
	public void record(String siteCode, long actorId, long targetId, String clientIp, Set<Long> before,
			Set<Long> after) {
		StaffAccount actor = accounts.findById(actorId).orElseThrow();
		StaffAccount target = accounts.findById(targetId).orElseThrow();
		String detail = objectMapper.writeValueAsString(new AssignmentChange(siteCode,
				before.stream().sorted().toList(), after.stream().sorted().toList()));
		audit.record(StaffAuditEventType.RBAC_ASSIGNMENT_CHANGED, actor, target.id(), target.username(), clientIp,
				detail);
	}

	private record AssignmentChange(String siteCode, List<Long> before, List<Long> after) {
	}
}