package cn.tripcrm.cms.server.rbac.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;

import java.util.Objects;
import java.util.Set;

public record Role(Long id, long siteId, String code, String name, boolean builtIn, long version,
		Set<Permission> permissions) {

	public Role {
		code = requireText(code, "code", 64);
		name = requireText(name, "name", 120);
		permissions = SiteRolePermissions.of(Objects.requireNonNull(permissions, "permissions")).permissions();
	}

	public static Role create(long siteId, String code, String name, Set<Permission> permissions,
			PermissionGrantPolicy policy) {
		policy.requireRoleChange(Set.of(), permissions);
		return new Role(null, siteId, code, name, false, 0, permissions);
	}

	public Role change(String name, Set<Permission> permissions, PermissionGrantPolicy policy) {
		policy.requireRoleChange(this.permissions, permissions);
		return new Role(id, siteId, code, name, builtIn, version, permissions);
	}

	public void requireDeletable() {
		if (builtIn) {
			throw new BusinessException(RbacErrorCode.BUILT_IN_ROLE_DELETE_FORBIDDEN);
		}
	}

	private static String requireText(String value, String field, int maxLength) {
		if (value == null || value.isBlank()) {
			throw BusinessException.invalidField(RbacErrorCode.INVALID_RBAC_ROLE, field, "RBAC_ROLE_FIELD_REQUIRED");
		}
		String normalized = value.strip();
		if (normalized.length() > maxLength) {
			throw BusinessException.invalidField(RbacErrorCode.INVALID_RBAC_ROLE, field, "RBAC_ROLE_FIELD_TOO_LONG", maxLength);
		}
		return normalized;
	}
}