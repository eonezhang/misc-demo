package cn.tripcrm.cms.server.common.security;

import cn.tripcrm.cms.server.rbac.application.port.RoleAudit;
import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.staff.application.StaffAuditTrail;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffAuditEventType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Component
public class RbacRoleAuditAdapter implements RoleAudit {

	private final StaffAccountRepository accounts;
	private final StaffAuditTrail audit;
	private final ObjectMapper objectMapper;

	public RbacRoleAuditAdapter(StaffAccountRepository accounts, StaffAuditTrail audit, ObjectMapper objectMapper) {
		this.accounts = accounts;
		this.audit = audit;
		this.objectMapper = objectMapper;
	}

	@Override
	public void record(String siteCode, long actorId, String clientIp, Action action, Role before, Role after) {
		StaffAccount actor = accounts.findById(actorId).orElseThrow();
		StaffAuditEventType event = switch (action) {
			case CREATED -> StaffAuditEventType.RBAC_ROLE_CREATED;
			case UPDATED -> StaffAuditEventType.RBAC_ROLE_UPDATED;
			case DELETED -> StaffAuditEventType.RBAC_ROLE_DELETED;
		};
		String detail = objectMapper.writeValueAsString(new RoleChange(siteCode, snapshot(before), snapshot(after)));
		audit.record(event, actor, null, null, clientIp, detail);
	}

	private static RoleState snapshot(Role role) {
		return role == null ? null : new RoleState(role.id(), role.code(), role.name(),
				role.permissions().stream().map(Permission::code).sorted().toList());
	}

	private record RoleChange(String siteCode, RoleState before, RoleState after) {
	}

	private record RoleState(Long id, String code, String name, List<String> permissions) {
	}
}