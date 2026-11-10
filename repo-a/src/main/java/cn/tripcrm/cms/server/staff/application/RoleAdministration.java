package cn.tripcrm.cms.server.staff.application;

import cn.tripcrm.cms.server.site.domain.RolePermissionRepository;
import cn.tripcrm.cms.server.site.domain.SiteRole;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.SiteRolePermissions;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import cn.tripcrm.cms.server.staff.domain.StaffAuditEventType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * 全局角色到权限映射的读写。三个内置角色由枚举定义，没有创建/删除入口；
 * 编辑整组替换，写入前由 SiteRolePermissions 挡住平台级独占权限。
 */
@Service
public class RoleAdministration {

	private final RolePermissionRepository roles;
	private final StaffAccountRepository accounts;
	private final StaffAuditTrail audit;

	public RoleAdministration(RolePermissionRepository roles, StaffAccountRepository accounts,
			StaffAuditTrail audit) {
		this.roles = roles;
		this.accounts = accounts;
		this.audit = audit;
	}

	@Transactional(readOnly = true)
	public List<RolePermissionView> findAll() {
		return Arrays.stream(SiteRole.values())
				.map(role -> RolePermissionView.of(role, roles.permissionsOf(role)))
				.toList();
	}

	@Transactional
	public RolePermissionView replace(SiteRole role, Set<Permission> permissions, Long actorId, String clientIp) {
		SiteRolePermissions checked = SiteRolePermissions.of(permissions);
		roles.replace(role, checked);
		StaffAccount actor = accounts.findById(actorId)
				.orElseThrow(() -> new IllegalStateException("the authenticated staff account disappeared"));
		String codes = String.join(",", RolePermissionView.of(role, checked.permissions()).permissions());
		audit.record(StaffAuditEventType.ROLE_PERMISSIONS_CHANGED, actor, null, null, clientIp,
				role.name() + " = " + codes);
		return RolePermissionView.of(role, checked.permissions());
	}
}
