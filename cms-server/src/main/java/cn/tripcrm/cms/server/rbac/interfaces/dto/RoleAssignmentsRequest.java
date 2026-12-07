package cn.tripcrm.cms.server.rbac.interfaces.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.Set;

public record RoleAssignmentsRequest(
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		@PositiveOrZero(message = "{validation.EXPECTED_VERSION_NON_NEGATIVE}") Long expectedVersion,
		@NotNull(message = "{validation.ROLES_REQUIRED}")
		Set<@NotNull(message = "{validation.RBAC_ROLE_ID_INVALID}")
				@Positive(message = "{validation.RBAC_ROLE_ID_INVALID}") Long> roleIds) {
}