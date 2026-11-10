package cn.tripcrm.cms.server.interfaces.rest.site.dto;

/** 把账号加入站点或调整其本站角色。 */
public record AssignSiteMemberRequest(Long staffAccountId, String role) {
}
