package cn.tripcrm.cms.server.interfaces.rest.column.dto;

/**
 * 创建栏目：code 与 name 必填（规则由领域裁定），parentCode 缺省为顶层，
 * sortOrder 缺省为 0。树只在创建时生长。
 */
public record CreateColumnRequest(String code, String name, String parentCode, Integer sortOrder) {
}
