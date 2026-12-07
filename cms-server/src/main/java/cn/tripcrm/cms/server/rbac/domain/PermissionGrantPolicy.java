package cn.tripcrm.cms.server.rbac.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;

import java.util.EnumSet;
import java.util.Set;

public record PermissionGrantPolicy(Set<Permission> actorPermissions, boolean platformAdmin) {

	public PermissionGrantPolicy {
		actorPermissions = Set.copyOf(actorPermissions);
	}

	public void requireRoleChange(Set<Permission> current, Set<Permission> replacement) {
		SiteRolePermissions.of(replacement);
		EnumSet<Permission> added = EnumSet.noneOf(Permission.class);
		added.addAll(replacement);
		added.removeAll(current);
		requireGrantable(added);
	}

	public void requireAssignment(Set<Permission> rolePermissions) {
		SiteRolePermissions.of(rolePermissions);
		requireGrantable(rolePermissions);
	}

	private void requireGrantable(Set<Permission> permissions) {
		if (!platformAdmin && !actorPermissions.containsAll(permissions)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
	}
}