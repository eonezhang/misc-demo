package cn.tripcrm.cms.server.application.site;

/** 站点成员读模型：账号、用户名与本站角色。 */
public record SiteMemberView(Long staffAccountId, String username, String role) {
}
