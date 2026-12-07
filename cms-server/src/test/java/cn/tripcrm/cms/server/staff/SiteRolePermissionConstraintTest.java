package cn.tripcrm.cms.server.staff;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.PlatformRole;
import cn.tripcrm.cms.server.rbac.domain.SiteRolePermissions;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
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
					.isInstanceOfSatisfying(BusinessException.class, ex -> {
						assertThat(ex.is(RbacErrorCode.INVALID_ROLE_PERMISSIONS)).isTrue();
						assertThat(ex.fieldViolations().getFirst().ruleCode())
								.isEqualTo("PLATFORM_PERMISSION_NOT_GRANTABLE");
					});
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

	@Test
	void roleManagementIsGrantableToSiteRoles() {
		assertThat(Permission.byCode("role:manage")).contains(Permission.ROLE_MANAGE);
		assertThat(SiteRolePermissions.of(Set.of(Permission.ROLE_MANAGE)).permissions())
				.containsExactly(Permission.ROLE_MANAGE);
		assertThat(Permission.platformExclusivePermissions()).doesNotContain(Permission.ROLE_MANAGE);
	}
}
