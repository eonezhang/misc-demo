package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 把账号加入站点或调整其本站角色。 */
@Schema(description = "添加或调整站点成员请求")
public record AssignSiteMemberRequest(
		@Schema(description = "员工账号 ID", example = "1001", requiredMode = Schema.RequiredMode.REQUIRED)
		Long staffAccountId,
		@Schema(description = "分配的角色名称（ADMIN、EDITOR、AUTHOR）", example = "EDITOR", requiredMode = Schema.RequiredMode.REQUIRED)
		String role) {
}
