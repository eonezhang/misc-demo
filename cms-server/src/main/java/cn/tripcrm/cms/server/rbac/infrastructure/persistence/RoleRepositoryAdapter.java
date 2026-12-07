package cn.tripcrm.cms.server.rbac.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleRepository;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Repository
public class RoleRepositoryAdapter implements RoleRepository {

	private final JdbcTemplate jdbc;

	public RoleRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void lockSite(long siteId) {
		jdbc.queryForObject("select id from site where id = ? for update", Long.class, siteId);
	}

	@Override
	public List<Role> findAll(long siteId) {
		return read("where role.site_id = ?", siteId);
	}

	@Override
	public Optional<Role> findById(long siteId, long roleId) {
		return read("where role.site_id = ? and role.id = ?", siteId, roleId).stream().findFirst();
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Role create(Role role) {
		try {
			Long roleId = jdbc.queryForObject("""
					insert into rbac_role (site_id, code, name, built_in, version)
					values (?, ?, ?, ?, ?) returning id
					""", Long.class, role.siteId(), role.code(), role.name(), role.builtIn(), role.version());
			replacePermissions(roleId, role.permissions());
			return findById(role.siteId(), roleId).orElseThrow();
		} catch (DataIntegrityViolationException exception) {
			if (hasConstraint(exception, "uq_rbac_role_site_code")) {
				throw BusinessException.withCause(RbacErrorCode.RBAC_ROLE_CODE_CONFLICT, exception);
			}
			throw exception;
		}
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Role update(Role role) {
		int updated = jdbc.update("""
				update rbac_role set name = ?, version = version + 1
				where site_id = ? and id = ? and version = ?
				""", role.name(), role.siteId(), role.id(), role.version());
		if (updated == 0) {
			throw versionConflict(role);
		}
		replacePermissions(role.id(), role.permissions());
		return findById(role.siteId(), role.id()).orElseThrow();
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void delete(Role role) {
		role.requireDeletable();
		try {
			int deleted = jdbc.update("delete from rbac_role where site_id = ? and id = ? and version = ?",
					role.siteId(), role.id(), role.version());
			if (deleted == 0) {
				throw versionConflict(role);
			}
		} catch (DataIntegrityViolationException exception) {
			if (hasConstraint(exception, "fk_rbac_assignment_role")) {
				throw BusinessException.withCause(RbacErrorCode.RBAC_ROLE_IN_USE, exception);
			}
			throw exception;
		}
	}

	private List<Role> read(String where, Object... parameters) {
		Map<Long, RoleRow> rows = new LinkedHashMap<>();
		jdbc.query("""
				select role.id, role.site_id, role.code, role.name, role.built_in, role.version, permission.permission
				from rbac_role role left join rbac_role_permission permission on permission.role_id = role.id
				""" + where + " order by role.id, permission.permission", result -> {
			long id = result.getLong("id");
			RoleRow role = rows.get(id);
			if (role == null) {
				role = new RoleRow(id, result.getLong("site_id"), result.getString("code"),
						result.getString("name"), result.getBoolean("built_in"), result.getLong("version"),
						EnumSet.noneOf(Permission.class));
				rows.put(id, role);
			}
			String code = result.getString("permission");
			if (code != null) {
				role.permissions().add(Permission.byCode(code)
						.orElseThrow(() -> new IllegalStateException("unknown role permission: " + code)));
			}
		}, parameters);
		List<Role> roles = new ArrayList<>();
		for (RoleRow row : rows.values()) {
			roles.add(new Role(row.id(), row.siteId(), row.code(), row.name(), row.builtIn(), row.version(),
					row.permissions()));
		}
		return roles;
	}

	private void replacePermissions(long roleId, Set<Permission> permissions) {
		jdbc.update("delete from rbac_role_permission where role_id = ?", roleId);
		if (permissions.isEmpty()) {
			return;
		}
		jdbc.batchUpdate("insert into rbac_role_permission (role_id, permission) values (?, ?)",
				permissions, permissions.size(), (statement, permission) -> {
					statement.setLong(1, roleId);
					statement.setString(2, permission.code());
				});
	}

	private BusinessException versionConflict(Role role) {
		return findById(role.siteId(), role.id())
				.map(current -> new BusinessException(RbacErrorCode.RBAC_ROLE_VERSION_CONFLICT)
						.withProperty("currentVersion", current.version()))
				.orElseGet(() -> new BusinessException(RbacErrorCode.RBAC_ROLE_NOT_FOUND));
	}

	private static boolean hasConstraint(Throwable exception, String constraint) {
		for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
			if (cause.getMessage() != null && cause.getMessage().contains(constraint)) {
				return true;
			}
		}
		return false;
	}

	private record RoleRow(long id, long siteId, String code, String name, boolean builtIn, long version,
			Set<Permission> permissions) {
	}
}