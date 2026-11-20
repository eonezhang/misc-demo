package cn.tripcrm.cms.server.staff.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 后台登录请求体：JSON，不是 form-urlencoded。 */
@Schema(description = "后台员工登录凭据")
public record AdminLoginRequest(
		@Schema(description = "登录用户名", example = "superadmin", requiredMode = Schema.RequiredMode.REQUIRED)
		String username,
		@Schema(description = "登录密码", example = "Admin@123456", requiredMode = Schema.RequiredMode.REQUIRED)
		String password) {
}
