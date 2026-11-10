package cn.tripcrm.cms.server.interfaces.rest.column.dto;

/**
 * 更新栏目：expectedVersion 必填；code 与 name 必填，sortOrder 与 enabled 缺省保持现值。
 * 层级归属不在更新范围内：栏目不支持改挂父栏目。
 */
public record UpdateColumnRequest(Long expectedVersion, String code, String name, Integer sortOrder,
		Boolean enabled) {
}
