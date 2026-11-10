package cn.tripcrm.cms.server.interfaces.rest.site.dto;

/** 建站请求体：本期只认 siteCode 与名称，其余配置后补（工单 03）。 */
public record CreateSiteRequest(String siteCode, String name) {
}
