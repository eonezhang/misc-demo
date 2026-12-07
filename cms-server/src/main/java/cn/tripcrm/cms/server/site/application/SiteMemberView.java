package cn.tripcrm.cms.server.site.application;

import java.time.Instant;
import java.util.List;

/** 站点成员读模型：账号、用户名与本站角色。 */
public record SiteMemberView(Long staffAccountId, String username, String role, List<String> roles, Instant joinedAt) {
}
