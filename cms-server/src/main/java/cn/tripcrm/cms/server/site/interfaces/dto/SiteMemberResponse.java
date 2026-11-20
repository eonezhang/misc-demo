package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.site.application.SiteMemberView;
import io.swagger.v3.oas.annotations.media.Schema;

/** HTTP 契约：站点成员及其本站角色。 */
@Schema(description = "站点成员响应")
public record SiteMemberResponse(
		@Schema(description = "员工账号 ID", example = "1001")
		Long staffAccountId,
		@Schema(description = "员工登录用户名", example = "editor_zhang")
		String username,
		@Schema(description = "在本站持有的角色（ADMIN、EDITOR、AUTHOR）", example = "EDITOR")
		String role) {

	public static SiteMemberResponse of(SiteMemberView view) {
		return new SiteMemberResponse(view.staffAccountId(), view.username(), view.role());
	}
}
