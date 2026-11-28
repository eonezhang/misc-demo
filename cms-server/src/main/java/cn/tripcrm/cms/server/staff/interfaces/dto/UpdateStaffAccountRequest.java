package cn.tripcrm.cms.server.staff.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 部分更新：expectedVersion 必填，enabled 与 password 至少给一个。 */
@Schema(description = "更新员工账号请求（启停或重置密码）")
public record UpdateStaffAccountRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本号一致）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "是否启用账号（可选）", example = "false")
		Boolean enabled,
		@Schema(description = "新密码（可选，重置密码时传入）", example = "NewPass@2026!")
		String password) {
}
