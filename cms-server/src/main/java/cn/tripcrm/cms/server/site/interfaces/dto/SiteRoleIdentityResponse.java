package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** /me 里的一条站点身份：前端只认 permissions，不解析角色名。 */
@Schema(description = "当前账号在特定站点的角色与权限信息")
public record SiteRoleIdentityResponse(
		@Schema(description = "站点标识码", example = "tech-blog")
		String siteCode,
		@Schema(description = "单角色兼容字段；零个或多个角色时为 null", example = "ADMIN")
		String role,
		@Schema(description = "本站角色编码列表")
		List<String> roles,
		@Schema(description = "在本站拥有的权限码列表", example = "[\"article:publish\", \"siteConfig:manage\"]")
		List<String> permissions) {
}
