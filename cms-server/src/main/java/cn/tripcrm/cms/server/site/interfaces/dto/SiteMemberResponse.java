package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** HTTP 契约：站点成员及其本站角色。 */
@Schema(description = "站点成员响应")
public record SiteMemberResponse(
		@Schema(description = "员工账号 ID", example = "1001")
		Long staffAccountId,
		@Schema(description = "员工登录用户名", example = "editor_zhang")
		String username,
		@Schema(description = "单角色兼容字段；零个或多个角色时为 null", example = "EDITOR")
		String role,
		@Schema(description = "在本站持有的角色编码")
		List<String> roles,
		@Schema(description = "加入站点的时间")
		Instant joinedAt) {
}
