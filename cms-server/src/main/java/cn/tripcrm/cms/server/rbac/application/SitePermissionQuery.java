package cn.tripcrm.cms.server.rbac.application;

import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.RoleAssignments;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleAssignmentRepository;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleRepository;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SitePermissionQuery {

	private final RoleRepository roles;
	private final RoleAssignmentRepository assignments;

	public SitePermissionQuery(RoleRepository roles, RoleAssignmentRepository assignments) {
		this.roles = roles;
		this.assignments = assignments;
	}

	@Transactional(readOnly = true)
	public SitePermissions of(long siteId, long actorId) {
		Set<Long> roleIds = assignments.findByAccount(siteId, actorId)
				.map(RoleAssignments::roleIds).orElse(Set.of());
		List<Role> assigned = roles.findAll(siteId).stream().filter(role -> roleIds.contains(role.id())).toList();
		EnumSet<Permission> permissions = EnumSet.noneOf(Permission.class);
		assigned.forEach(role -> permissions.addAll(role.permissions()));
		return new SitePermissions(assigned.stream().map(Role::code).sorted().toList(), Set.copyOf(permissions));
	}

	@Transactional(readOnly = true)
	public Set<Permission> permissionsOf(long siteId, long actorId) {
		return assignments.permissionsOf(siteId, actorId);
	}

	@Transactional(readOnly = true)
	public Map<Long, List<String>> rolesByAccount(long siteId) {
		Map<Long, Role> rolesById = roles.findAll(siteId).stream()
				.collect(Collectors.toMap(Role::id, Function.identity()));
		return assignments.roleIdsByAccount(siteId).entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().stream()
						.map(rolesById::get).filter(java.util.Objects::nonNull).map(Role::code).sorted().toList()));
	}

	public record SitePermissions(List<String> roles, Set<Permission> permissions) {
	}
}