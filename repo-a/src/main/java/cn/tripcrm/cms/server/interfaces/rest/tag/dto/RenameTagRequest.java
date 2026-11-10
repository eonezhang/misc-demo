package cn.tripcrm.cms.server.interfaces.rest.tag.dto;

/** 改名：expectedVersion 必填，name 规则由领域裁定。 */
public record RenameTagRequest(Long expectedVersion, String name) {
}
