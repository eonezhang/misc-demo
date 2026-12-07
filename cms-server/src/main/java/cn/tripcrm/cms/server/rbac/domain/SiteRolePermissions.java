package cn.tripcrm.cms.server.rbac.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * 站点内 Role 的权限集合：平台级权限点（site:create / site:disable / siteMembership:manage）
 * 只属于站点之外的 SUPER_ADMIN，永不可被授予任何站点内 Role（ADR-0004，代码层面的硬约束）。
 * 角色到权限的映射（工单 04）在写入前必须以此对象承载集合，约束因此落在代码里而非配置里。
 */
public final class SiteRolePermissions {

	private final Set<Permission> permissions;

	private SiteRolePermissions(Set<Permission> permissions) {
		this.permissions = Collections.unmodifiableSet(permissions);
	}

	public static SiteRolePermissions of(Set<Permission> permissions) {
		EnumSet<Permission> copy = EnumSet.noneOf(Permission.class);
		copy.addAll(permissions);
		for (Permission permission : copy) {
			if (permission.platformExclusive()) {
				throw BusinessException.invalidField(RbacErrorCode.INVALID_ROLE_PERMISSIONS,
						"permissions", "PLATFORM_PERMISSION_NOT_GRANTABLE");
			}
		}
		return new SiteRolePermissions(copy);
	}

	public Set<Permission> permissions() {
		return permissions;
	}
}
