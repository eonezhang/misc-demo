package cn.tripcrm.cms.server.interfaces.rest.tag.dto;

/** 创建/复用标签：name 必填，规则（1–30、去首尾空白、大小写不敏感归一）由领域裁定。 */
public record CreateTagRequest(String name) {
}
