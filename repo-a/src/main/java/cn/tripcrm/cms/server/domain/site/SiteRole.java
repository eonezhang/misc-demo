package cn.tripcrm.cms.server.domain.site;

import java.util.Optional;

/**
 * 站点内固定三个角色（本期不做自定义角色，也不可删除）。
 * 角色的权力是数据库里的 Permission 集合，判定只看 Permission；枚举本身不再携带权限，
 * 免得代码里的默认值与库里的可编辑映射出现第二份真相。
 */
public enum SiteRole {

	EDITOR,
	AUDITOR,
	ADMIN;

	public static Optional<SiteRole> byName(String name) {
		if (name == null) {
			return Optional.empty();
		}
		for (SiteRole role : values()) {
			if (role.name().equals(name)) {
				return Optional.of(role);
			}
		}
		return Optional.empty();
	}
}
