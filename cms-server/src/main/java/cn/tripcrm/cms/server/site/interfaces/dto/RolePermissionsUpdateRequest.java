package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** 整组替换：不做增量增删，编辑一次就是一份新的权限集合。 */
@Schema(description = "全量替换角色权限请求")
public record RolePermissionsUpdateRequest(
		@Schema(description = "全量权限码列表（整组替换，不支持增量）", example = "[\"site:view\", \"article:publish\"]", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.PERMISSIONS_REQUIRED}")
		List<String> permissions) {
}
