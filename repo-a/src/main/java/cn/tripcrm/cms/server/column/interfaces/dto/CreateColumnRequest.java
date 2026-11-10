package cn.tripcrm.cms.server.column.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 创建栏目：code 与 name 必填（规则由领域裁定），parentCode 缺省为顶层，
 * sortOrder 缺省为 0。树只在创建时生长。
 */
@Schema(description = "创建栏目请求")
public record CreateColumnRequest(
		@Schema(description = "栏目唯一标识编码（同站唯一）", example = "tech", requiredMode = Schema.RequiredMode.REQUIRED)
		String code,
		@Schema(description = "栏目显示名称", example = "技术前沿", requiredMode = Schema.RequiredMode.REQUIRED)
		String name,
		@Schema(description = "父栏目编码（缺省为顶级栏目）", example = "news")
		String parentCode,
		@Schema(description = "排序权重（数值越小排序越靠前，缺省为 0）", example = "10")
		Integer sortOrder) {
}
