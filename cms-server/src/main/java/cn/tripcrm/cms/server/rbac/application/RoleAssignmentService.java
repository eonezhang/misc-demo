package cn.tripcrm.cms.server.rbac.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.rbac.application.port.AssignmentAudit;
import cn.tripcrm.cms.server.rbac.application.port.GovernanceActorLookup;
import cn.tripcrm.cms.server.rbac.application.port.GovernanceActorLookup.GovernanceActor;
import cn.tripcrm.cms.server.rbac.domain.PermissionGrantPolicy;
import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.RoleAssignments;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleAssignmentRepository;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleRepository;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RoleAssignmentService {

	private final GovernanceActorLookup actors;
	private final RoleRepository roles;
	private final RoleAssignmentRepository assignments;
	private final AssignmentAudit audit;

	public RoleAssignmentService(GovernanceActorLookup actors, RoleRepository roles,
			RoleAssignmentRepository assignments, AssignmentAudit audit) {
		this.actors = actors;
		this.roles = roles;
		this.assignments = assignments;
		this.audit = audit;
	}

	@Transactional(readOnly = true)
	public RoleAssignments read(String siteCode, long actorId, long targetId) {
		GovernanceActor actor = actors.resolve(siteCode, actorId);
		authorize(actor);
		return assignments.findByAccount(actor.siteId(), targetId)
				.orElseThrow(actors::targetNotMember);
	}

	@Transactional
	public RoleAssignments replace(String siteCode, long actorId, long targetId, long expectedVersion,
			Set<Long> roleIds, String clientIp) {
		GovernanceActor actor = actors.resolve(siteCode, actorId);
		roles.lockSite(actor.siteId());
		actor = actors.resolve(siteCode, actorId);
		PermissionGrantPolicy policy = authorize(actor);
		RoleAssignments current = assignments.findByAccount(actor.siteId(), targetId)
				.orElseThrow(actors::targetNotMember);
		if (current.version() != expectedVersion) {
			throw new BusinessException(RbacErrorCode.RBAC_MEMBERSHIP_VERSION_CONFLICT)
					.withProperty("currentVersion", current.version());
		}
		Set<Long> added = new HashSet<>(roleIds);
		added.removeAll(current.roleIds());
		Map<Long, Role> rolesById = roles.findAll(actor.siteId()).stream()
				.collect(Collectors.toMap(Role::id, Function.identity()));
		for (Long roleId : roleIds) {
			Role role = rolesById.get(roleId);
			if (role == null) {
				throw new BusinessException(RbacErrorCode.RBAC_ROLE_NOT_FOUND);
			}
			if (added.contains(roleId)) {
				policy.requireAssignment(role.permissions());
			}
		}
		assignments.replace(actor.siteId(), current.membershipId(), expectedVersion, roleIds);
		RoleAssignments updated = assignments.findByAccount(actor.siteId(), targetId).orElseThrow();
		audit.record(siteCode, actorId, targetId, clientIp, current.roleIds(), updated.roleIds());
		return updated;
	}

	private PermissionGrantPolicy authorize(GovernanceActor actor) {
		if (actor.platformAdmin()) {
			return new PermissionGrantPolicy(Set.of(), true);
		}
		assignments.findByAccount(actor.siteId(), actor.actorId())
				.orElseThrow(actors::actorNotMember);
		Set<Permission> permissions = assignments.permissionsOf(actor.siteId(), actor.actorId());
		if (!permissions.contains(Permission.STAFF_ACCOUNT_MANAGE)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return new PermissionGrantPolicy(permissions, false);
	}
}