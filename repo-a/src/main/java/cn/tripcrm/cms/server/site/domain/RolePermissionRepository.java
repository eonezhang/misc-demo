package cn.tripcrm.cms.server.site.domain;

import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.SiteRolePermissions;

import java.util.Map;
import java.util.Set;

/**
 * 出站端口：全局唯一的角色到权限映射。三个内置角色的存在是代码事实，
 * 这里只存放它们各自的 Permission 集合；写入必须经 {@link SiteRolePermissions} 过滤。
 */
public interface RolePermissionRepository {

	Map<SiteRole, Set<Permission>> findAll();

	Set<Permission> permissionsOf(SiteRole role);

	/** 整组替换：角色到权限的映射没有增量语义，一次编辑就是一份新集合。 */
	void replace(SiteRole role, SiteRolePermissions permissions);
}
