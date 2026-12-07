package cn.tripcrm.cms.server.rbac.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.rbac.domain.RoleAssignments;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleAssignmentRepository;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Repository
public class RoleAssignmentRepositoryAdapter implements RoleAssignmentRepository {

	private final JdbcTemplate jdbc;

	public RoleAssignmentRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<RoleAssignments> findByAccount(long siteId, long staffAccountId) {
		return jdbc.query("""
				select membership.id, membership.role_version, assignment.role_id
				from site_membership membership
				left join rbac_membership_role assignment on assignment.site_id = membership.site_id
				    and assignment.membership_id = membership.id
				where membership.site_id = ? and membership.staff_account_id = ?
				""", result -> {
			if (!result.next()) {
				return Optional.empty();
			}
			long membershipId = result.getLong("id");
			long version = result.getLong("role_version");
			Set<Long> roleIds = new HashSet<>();
			do {
				Long roleId = result.getObject("role_id", Long.class);
				if (roleId != null) {
					roleIds.add(roleId);
				}
			} while (result.next());
			return Optional.of(new RoleAssignments(membershipId, version, roleIds));
		}, siteId, staffAccountId);
	}

	@Override
	public Map<Long, Set<Long>> roleIdsByAccount(long siteId) {
		Map<Long, Set<Long>> result = new HashMap<>();
		jdbc.query("""
				select membership.staff_account_id, assignment.role_id
				from site_membership membership
				left join rbac_membership_role assignment on assignment.site_id = membership.site_id
				    and assignment.membership_id = membership.id
				where membership.site_id = ?
				""", row -> {
			Set<Long> roleIds = result.computeIfAbsent(row.getLong("staff_account_id"), ignored -> new HashSet<>());
			Long roleId = row.getObject("role_id", Long.class);
			if (roleId != null) roleIds.add(roleId);
		}, siteId);
		return result;
	}

	@Override
	public Set<Long> roleIdsOf(long siteId, long membershipId) {
		return Set.copyOf(jdbc.queryForList("""
				select role_id from rbac_membership_role where site_id = ? and membership_id = ?
				""", Long.class, siteId, membershipId));
	}

	@Override
	public Set<Permission> permissionsOf(long siteId, long staffAccountId) {
		EnumSet<Permission> permissions = EnumSet.noneOf(Permission.class);
		for (String code : jdbc.queryForList("""
				select distinct permission.permission
				from site_membership membership
				join rbac_membership_role assignment on assignment.site_id = membership.site_id
				    and assignment.membership_id = membership.id
				join rbac_role_permission permission on permission.role_id = assignment.role_id
				where membership.site_id = ? and membership.staff_account_id = ?
				""", String.class, siteId, staffAccountId)) {
			permissions.add(Permission.byCode(code)
					.orElseThrow(() -> new IllegalStateException("unknown role permission: " + code)));
		}
		return Set.copyOf(permissions);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void replace(long siteId, long membershipId, long expectedVersion, Set<Long> roleIds) {
		int updated = jdbc.update("""
				update site_membership set role_version = role_version + 1
				where site_id = ? and id = ? and role_version = ?
				""", siteId, membershipId, expectedVersion);
		if (updated == 0) {
			throw new BusinessException(RbacErrorCode.RBAC_MEMBERSHIP_VERSION_CONFLICT);
		}
		jdbc.update("delete from rbac_membership_role where site_id = ? and membership_id = ?", siteId, membershipId);
		if (!roleIds.isEmpty()) {
			jdbc.batchUpdate("insert into rbac_membership_role (site_id, membership_id, role_id) values (?, ?, ?)",
					roleIds, roleIds.size(), (statement, roleId) -> {
						statement.setLong(1, siteId);
						statement.setLong(2, membershipId);
						statement.setLong(3, roleId);
					});
		}
	}
}