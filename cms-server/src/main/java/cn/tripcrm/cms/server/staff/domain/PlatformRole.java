package cn.tripcrm.cms.server.staff.domain;

import cn.tripcrm.cms.server.rbac.domain.Permission;

import java.util.Set;

/** 站点之外的平台级角色（ADR-0004）。它不参与站点内 Role 体系。 */
public enum PlatformRole {

	SUPER_ADMIN;

	/**
	 * 超管独占的权限点就是全部平台级独占权限；它们永不允许被编辑进任何站点内角色
	 * （硬约束由 SiteRolePermissions 承载）。分类只在一处定义。
	 */
	public Set<Permission> permissions() {
		return Permission.platformExclusivePermissions();
	}
}
