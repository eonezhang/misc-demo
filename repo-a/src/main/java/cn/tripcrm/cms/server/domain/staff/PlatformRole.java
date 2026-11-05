package cn.tripcrm.cms.server.domain.staff;

import java.util.EnumSet;
import java.util.Set;

/** 站点之外的平台级角色（ADR-0004）。它不参与站点内 Role 体系。 */
public enum PlatformRole {

	SUPER_ADMIN;

	/**
	 * 超管独占的三个权限点写死在代码里：它们可以被授予，但永不允许被编辑进任何站点内角色。
	 */
	public Set<Permission> permissions() {
		return EnumSet.of(Permission.SITE_CREATE, Permission.SITE_DISABLE, Permission.SITE_MEMBERSHIP_MANAGE);
	}
}
