package cn.tripcrm.cms.server.staff.interfaces.dto;

import cn.tripcrm.cms.server.staff.domain.PasswordPolicy;
import cn.tripcrm.cms.server.staff.domain.StaffUsername;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 建号只收登录名与初始密码；平台角色不通过 HTTP 授予。 */
@Schema(description = "创建平台员工账号请求")
public record CreateStaffAccountRequest(
		@Schema(description = "用户名（1-64字符）", example = "editor_wang", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.USERNAME_REQUIRED}")
		@Size(max = StaffUsername.MAX_LENGTH, message = "{validation.USERNAME_TOO_LONG}")
		String username,
		@Schema(description = "初始密码（12位以上且包含大小写字母与数字）", example = "Wang@2026!", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.PASSWORD_TOO_SHORT}")
		@Size(min = PasswordPolicy.MIN_LENGTH, message = "{validation.PASSWORD_TOO_SHORT}")
		String password) {

	public CreateStaffAccountRequest {
		username = username == null ? null : username.strip();
	}
}
