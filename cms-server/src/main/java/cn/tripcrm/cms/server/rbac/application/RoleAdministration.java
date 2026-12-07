package cn.tripcrm.cms.server.rbac.application;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.rbac.application.port.GovernanceActorLookup;
import cn.tripcrm.cms.server.rbac.application.port.GovernanceActorLookup.GovernanceActor;
import cn.tripcrm.cms.server.rbac.application.port.RoleAudit;
import cn.tripcrm.cms.server.rbac.domain.PermissionGrantPolicy;
import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleAssignmentRepository;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleRepository;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service("siteRoleAdministration")
public class RoleAdministration {

	private final GovernanceActorLookup actors;
	private final RoleRepository roles;
	private final RoleAssignmentRepository assignments;
	private final RoleAudit audit;

	public RoleAdministration(GovernanceActorLookup actors, RoleRepository roles,
			RoleAssignmentRepository assignments, RoleAudit audit) {
		this.actors = actors;
		this.roles = roles;
		this.assignments = assignments;
		this.audit = audit;
	}

	@Transactional(readOnly = true)
	public List<Role> list(String siteCode, long actorId) {
		GovernanceActor actor = actors.resolve(siteCode, actorId);
		authorizeListing(actor);
		return roles.findAll(actor.siteId());
	}

	@Transactional
	public Role create(String siteCode, long actorId, String code, String name, Set<Permission> permissions,
			String clientIp) {
		GovernanceActor actor = lockedActor(siteCode, actorId);
		Role created = roles.create(Role.create(actor.siteId(), code, name, permissions, authorize(actor)));
		audit.record(siteCode, actorId, clientIp, RoleAudit.Action.CREATED, null, created);
		return created;
	}

	@Transactional
	public Role update(String siteCode, long actorId, long roleId, long expectedVersion, String name,
			Set<Permission> permissions, String clientIp) {
		GovernanceActor actor = lockedActor(siteCode, actorId);
		PermissionGrantPolicy policy = authorize(actor);
		Role current = requireRole(actor.siteId(), roleId);
		if (current.version() != expectedVersion) {
			throw new BusinessException(RbacErrorCode.RBAC_ROLE_VERSION_CONFLICT)
					.withProperty("currentVersion", current.version());
		}
		Role updated = roles.update(current.change(name, permissions, policy));
		audit.record(siteCode, actorId, clientIp, RoleAudit.Action.UPDATED, current, updated);
		return updated;
	}

	@Transactional
	public void delete(String siteCode, long actorId, long roleId, long expectedVersion, String clientIp) {
		GovernanceActor actor = lockedActor(siteCode, actorId);
		authorize(actor);
		Role current = requireRole(actor.siteId(), roleId);
		if (current.version() != expectedVersion) {
			throw new BusinessException(RbacErrorCode.RBAC_ROLE_VERSION_CONFLICT)
					.withProperty("currentVersion", current.version());
		}
		roles.delete(current);
		audit.record(siteCode, actorId, clientIp, RoleAudit.Action.DELETED, current, null);
	}

	private GovernanceActor lockedActor(String siteCode, long actorId) {
		GovernanceActor actor = actors.resolve(siteCode, actorId);
		roles.lockSite(actor.siteId());
		return actors.resolve(siteCode, actorId);
	}

	private PermissionGrantPolicy authorize(GovernanceActor actor) {
		if (actor.platformAdmin()) {
			return new PermissionGrantPolicy(Set.of(), true);
		}
		assignments.findByAccount(actor.siteId(), actor.actorId())
				.orElseThrow(actors::actorNotMember);
		Set<Permission> permissions = assignments.permissionsOf(actor.siteId(), actor.actorId());
		if (!permissions.contains(Permission.ROLE_MANAGE)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return new PermissionGrantPolicy(permissions, false);
	}

	private Role requireRole(long siteId, long roleId) {
		return roles.findById(siteId, roleId)
				.orElseThrow(() -> new BusinessException(RbacErrorCode.RBAC_ROLE_NOT_FOUND));
	}

	private void authorizeListing(GovernanceActor actor) {
		if (actor.platformAdmin()) {
			return;
		}
		assignments.findByAccount(actor.siteId(), actor.actorId())
				.orElseThrow(actors::actorNotMember);
		Set<Permission> permissions = assignments.permissionsOf(actor.siteId(), actor.actorId());
		if (!permissions.contains(Permission.ROLE_MANAGE) && !permissions.contains(Permission.STAFF_ACCOUNT_MANAGE)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
	}
}