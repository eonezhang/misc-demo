package cn.tripcrm.cms.server.staff.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 建号只收登录名与初始密码；平台角色不通过 HTTP 授予。 */
@Schema(description = "创建平台员工账号请求")
public record CreateStaffAccountRequest(
		@Schema(description = "用户名（3-32位小写字母、数字及下划线）", example = "editor_wang", requiredMode = Schema.RequiredMode.REQUIRED)
		String username,
		@Schema(description = "初始密码（8位以上且包含字母与数字）", example = "Wang@2026!", requiredMode = Schema.RequiredMode.REQUIRED)
		String password) {
}
