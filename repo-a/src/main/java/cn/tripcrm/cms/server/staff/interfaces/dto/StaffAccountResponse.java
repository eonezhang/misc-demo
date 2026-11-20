package cn.tripcrm.cms.server.staff.interfaces.dto;

import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** 账号的对外形状：永不包含密码散列。乐观锁只看 version。 */
@Schema(description = "平台员工账号响应（不包含密码散列）")
public record StaffAccountResponse(
		@Schema(description = "员工账号 ID", example = "1001")
		Long staffAccountId,
		@Schema(description = "登录用户名", example = "editor_wang")
		String username,
		@Schema(description = "账号是否启用", example = "true")
		boolean enabled,
		@Schema(description = "全局平台角色（如 SUPER_ADMIN，普通员工为 null）", example = "SUPER_ADMIN")
		String platformRole,
		@Schema(description = "当前版本号（乐观锁，更新时作为 expectedVersion 提交）", example = "1")
		long version,
		@Schema(description = "创建时间 (UTC)")
		Instant createdAt) {

	public static StaffAccountResponse of(StaffAccount account) {
		return new StaffAccountResponse(account.id(), account.username(), account.enabled(),
				account.platformRole() == null ? null : account.platformRole().name(),
				account.version(), account.createdAt());
	}
}
