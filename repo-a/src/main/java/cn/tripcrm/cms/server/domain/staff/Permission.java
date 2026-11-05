package cn.tripcrm.cms.server.domain.staff;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** 系统中可被授予的最小操作单位。判定只看 Permission，不看 Role 名。 */
public enum Permission {

	SITE_CREATE("site:create", true),
	SITE_DISABLE("site:disable", true),
	SITE_MEMBERSHIP_MANAGE("siteMembership:manage", true),
	// 站点内权限点：本期只有站点配置需要它，其余站点权限随各自工单加入（04 起）。
	SITE_CONFIG_MANAGE("siteConfig:manage", false);

	private final String code;
	private final boolean platformExclusive;

	Permission(String code, boolean platformExclusive) {
		this.code = code;
		this.platformExclusive = platformExclusive;
	}

	public String code() {
		return code;
	}

	/**
	 * 平台级独占权限只属于站点之外的 SUPER_ADMIN，永不可被授予任何站点内 Role
	 * （代码层面的硬约束，由 SiteRolePermissions 承载）。
	 */
	public boolean platformExclusive() {
		return platformExclusive;
	}

	/** 全部平台级独占权限点：角色到权限映射（工单 04）写入前据此校验。 */
	public static Set<Permission> platformExclusivePermissions() {
		EnumSet<Permission> result = EnumSet.noneOf(Permission.class);
		for (Permission permission : values()) {
			if (permission.platformExclusive()) {
				result.add(permission);
			}
		}
		return Collections.unmodifiableSet(result);
	}
}
