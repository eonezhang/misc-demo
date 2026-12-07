package cn.tripcrm.cms.server.rbac.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RoleCreateRequest(
		@NotBlank(message = "{validation.RBAC_ROLE_FIELD_REQUIRED}")
		@Size(max = 64, message = "{validation.RBAC_ROLE_CODE_TOO_LONG}") String code,
		@NotBlank(message = "{validation.RBAC_ROLE_FIELD_REQUIRED}")
		@Size(max = 120, message = "{validation.RBAC_ROLE_NAME_TOO_LONG}") String name,
		@NotNull(message = "{validation.PERMISSIONS_REQUIRED}")
		List<@NotBlank(message = "{validation.UNKNOWN_PERMISSION}") String> permissions) {
}