package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import cn.tripcrm.cms.server.application.site.SiteMemberView;

/** HTTP 契约：站点成员及其本站角色。 */
public record SiteMemberResponse(Long staffAccountId, String username, String role) {

	public static SiteMemberResponse of(SiteMemberView view) {
		return new SiteMemberResponse(view.staffAccountId(), view.username(), view.role());
	}
}
