package cn.tripcrm.cms.server.interfaces.rest.site.dto;

/** 站点启停请求体；没有物理删除，只能改这个开关。 */
public record ChangeSiteEnabledRequest(Boolean enabled) {
}
