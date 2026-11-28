package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 把账号加入站点或调整其本站角色。 */
@Schema(description = "添加或调整站点成员请求")
public record AssignSiteMemberRequest(
		@Schema(description = "员工账号 ID", example = "1001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.STAFF_ACCOUNT_REQUIRED}")
		Long staffAccountId,
		@Schema(description = "分配的角色名称（ADMIN、EDITOR、AUDITOR）", example = "EDITOR", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.ROLE_REQUIRED}")
		@OneOf(values = {"EDITOR", "AUDITOR", "ADMIN"}, ignoreCase = false, message = "{validation.UNKNOWN_ROLE}")
		String role) {
}
