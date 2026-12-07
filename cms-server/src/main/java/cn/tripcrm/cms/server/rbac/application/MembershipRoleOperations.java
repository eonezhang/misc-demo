package cn.tripcrm.cms.server.rbac.application;

import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.RoleAssignments;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleAssignmentRepository;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class MembershipRoleOperations {

	private final RoleRepository roles;
	private final RoleAssignmentRepository assignments;
	private final RoleAssignmentService roleAssignments;

	public MembershipRoleOperations(RoleRepository roles, RoleAssignmentRepository assignments,
			RoleAssignmentService roleAssignments) {
		this.roles = roles;
		this.assignments = assignments;
		this.roleAssignments = roleAssignments;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void lockSite(long siteId) {
		roles.lockSite(siteId);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void replaceWithBuiltIn(String siteCode, long siteId, long actorId, long accountId, String roleCode,
			String clientIp) {
		Role role = roles.findAll(siteId).stream().filter(candidate -> candidate.builtIn()
				&& candidate.code().equals(roleCode)).findFirst().orElseThrow();
		RoleAssignments current = assignments.findByAccount(siteId, accountId).orElseThrow();
		if (!current.roleIds().equals(Set.of(role.id()))) {
			roleAssignments.replace(siteCode, actorId, accountId, current.version(), Set.of(role.id()), clientIp);
		}
	}
}