package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.domain.staff.Permission;
import cn.tripcrm.cms.server.domain.staff.PlatformPermissionNotGrantableException;
import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import cn.tripcrm.cms.server.domain.staff.SiteRolePermissions;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 代码层面的硬约束（工单 02 验收项 7）：site:create / site:disable / siteMembership:manage
 * 只属于站点之外的 SUPER_ADMIN，永不可被授予任何站点内 Role。
 * 角色到权限映射的编辑接口属于工单 04，这里直接在承载集合的领域对象上断言"试图授予失败"。
 */
class SiteRolePermissionConstraintTest {

	@Test
	void eachPlatformExclusivePermissionIsRejectedWhenGrantedToASiteRole() {
		for (Permission permission : Permission.platformExclusivePermissions()) {
			assertThatThrownBy(() -> SiteRolePermissions.of(Set.of(permission)))
					.as(permission.code())
					.isInstanceOf(PlatformPermissionNotGrantableException.class);
		}
	}

	@Test
	void theExclusiveCodesAndSuperAdminPermissionsMatchTheThreeTheSpecNames() {
		assertThat(Permission.platformExclusivePermissions())
				.extracting(Permission::code)
				.containsExactlyInAnyOrder("site:create", "site:disable", "siteMembership:manage");
		assertThat(PlatformRole.SUPER_ADMIN.permissions())
				.extracting(Permission::code)
				.containsExactlyInAnyOrder("site:create", "site:disable", "siteMembership:manage");
	}

	@Test
	void anEmptyPermissionSetIsAValidSiteRolePermissionSet() {
		assertThat(SiteRolePermissions.of(Set.of()).permissions()).isEmpty();
	}
}
