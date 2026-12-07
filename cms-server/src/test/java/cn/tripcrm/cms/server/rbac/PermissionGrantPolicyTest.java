package cn.tripcrm.cms.server.rbac;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.rbac.domain.PermissionGrantPolicy;
import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PermissionGrantPolicyTest {

	private final PermissionGrantPolicy siteAdmin =
			new PermissionGrantPolicy(Set.of(Permission.ROLE_MANAGE, Permission.ARTICLE_UPDATE), false);

	@Test
	void siteAdminCanRetainOrRemovePermissionsTheyDoNotHold() {
		assertThatCode(() -> siteAdmin.requireRoleChange(Set.of(Permission.ARTICLE_APPROVE),
				Set.of(Permission.ARTICLE_APPROVE, Permission.ARTICLE_UPDATE))).doesNotThrowAnyException();
		assertThatCode(() -> siteAdmin.requireRoleChange(Set.of(Permission.ARTICLE_APPROVE), Set.of()))
				.doesNotThrowAnyException();
	}

	@Test
	void siteAdminCannotAddOrAssignPermissionsTheyDoNotHold() {
		assertThatThrownBy(() -> siteAdmin.requireRoleChange(Set.of(), Set.of(Permission.ARTICLE_APPROVE)))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(CommonErrorCode.FORBIDDEN)).isTrue());
		assertThatThrownBy(() -> siteAdmin.requireAssignment(Set.of(Permission.ARTICLE_APPROVE)))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(CommonErrorCode.FORBIDDEN)).isTrue());
	}

	@Test
	void platformAdminCanRestoreSitePermissionsButCannotGrantPlatformPermissions() {
		PermissionGrantPolicy platformAdmin = new PermissionGrantPolicy(Set.of(), true);
		assertThatCode(() -> platformAdmin.requireAssignment(Set.of(Permission.ARTICLE_APPROVE)))
				.doesNotThrowAnyException();
		assertThatThrownBy(() -> platformAdmin.requireRoleChange(Set.of(), Set.of(Permission.SITE_CREATE)))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(RbacErrorCode.INVALID_ROLE_PERMISSIONS)).isTrue());
	}

	@Test
	void policyCapturesAnImmutablePermissionSnapshot() {
		Set<Permission> permissions = java.util.EnumSet.of(Permission.ARTICLE_UPDATE);
		PermissionGrantPolicy policy = new PermissionGrantPolicy(permissions, false);
		permissions.clear();
		assertThatCode(() -> policy.requireAssignment(Set.of(Permission.ARTICLE_UPDATE))).doesNotThrowAnyException();
	}

	@Test
	void roleCreationAndChangesEnforceTheGrantPolicy() {
		Role role = Role.create(1L, " CUSTOM ", " Editor ", Set.of(Permission.ARTICLE_UPDATE), siteAdmin);
		assertThat(role.code()).isEqualTo("CUSTOM");
		assertThat(role.name()).isEqualTo("Editor");
		assertThat(role.builtIn()).isFalse();
		assertThatThrownBy(() -> role.change("Editor", Set.of(Permission.ARTICLE_APPROVE), siteAdmin))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(CommonErrorCode.FORBIDDEN)).isTrue());
	}

	@Test
	void builtInRolesCannotBeDeleted() {
		Role role = new Role(1L, 1L, "ADMIN", "Admin", true, 0, Set.of());
		assertThatThrownBy(role::requireDeletable)
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(RbacErrorCode.BUILT_IN_ROLE_DELETE_FORBIDDEN)).isTrue());
	}

	@Test
	void roleRequiresAValidCodeAndName() {
		assertThatThrownBy(() -> Role.create(1L, " ", "Editor", Set.of(), siteAdmin))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(RbacErrorCode.INVALID_RBAC_ROLE)).isTrue());
		assertThatThrownBy(() -> Role.create(1L, "EDITOR", "x".repeat(121), Set.of(), siteAdmin))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(RbacErrorCode.INVALID_RBAC_ROLE)).isTrue());
	}
}