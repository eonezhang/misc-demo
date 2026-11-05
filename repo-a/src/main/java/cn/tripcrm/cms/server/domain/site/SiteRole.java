package cn.tripcrm.cms.server.domain.site;

import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.SiteRolePermissions;

import java.util.Set;

/**
 * 站点内固定三个角色（本期不做自定义角色）。角色的权力是 Permission 集合，判定只看 Permission。
 * 每个角色的集合都经 {@link SiteRolePermissions} 过滤，平台级独占权限永远进不来（ADR-0004）。
 *
 * <p>本期只定义站点配置所需的 {@code siteConfig:manage}：EDITOR 与 AUDITOR 对配置只读，
 * 读权限由"是本站成员"表达，不走权限点。其余权限点随各工单加入。
 */
public enum SiteRole {

	EDITOR(Set.of()),
	AUDITOR(Set.of()),
	ADMIN(Set.of(Permission.SITE_CONFIG_MANAGE));

	private final Set<Permission> permissions;

	SiteRole(Set<Permission> granted) {
		this.permissions = SiteRolePermissions.of(granted).permissions();
	}

	public Set<Permission> permissions() {
		return permissions;
	}

	public boolean grants(Permission permission) {
		return permissions.contains(permission);
	}
}
