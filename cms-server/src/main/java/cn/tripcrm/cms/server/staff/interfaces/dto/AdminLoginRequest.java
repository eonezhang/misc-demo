package cn.tripcrm.cms.server.staff.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 后台登录请求体：JSON，不是 form-urlencoded。
 * 刻意不在此加 @NotBlank 校验：缺失或空白用户名按安全契约统一由认证用例返回 401 BAD_CREDENTIALS，
 * 与密码错误保持同等错误码（防止通过 400/401 差异探测字段逻辑）。
 */
@Schema(description = "后台员工登录凭据")
public record AdminLoginRequest(
		@Schema(description = "登录用户名", example = "superadmin", requiredMode = Schema.RequiredMode.REQUIRED)
		String username,
		@Schema(description = "登录密码", example = "Admin@123456", requiredMode = Schema.RequiredMode.REQUIRED)
		String password) {
}
