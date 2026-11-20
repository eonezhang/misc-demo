package cn.tripcrm.cms.server.column.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 更新栏目：expectedVersion 必填；code 与 name 必填，sortOrder 与 enabled 缺省保持现值。
 * 层级归属不在更新范围内：栏目不支持改挂父栏目。
 */
@Schema(description = "更新栏目请求")
public record UpdateColumnRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本号一致）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		Long expectedVersion,
		@Schema(description = "栏目编码", example = "tech", requiredMode = Schema.RequiredMode.REQUIRED)
		String code,
		@Schema(description = "栏目显示名称", example = "技术前沿", requiredMode = Schema.RequiredMode.REQUIRED)
		String name,
		@Schema(description = "排序权重（可选，缺省保持原值）", example = "10")
		Integer sortOrder,
		@Schema(description = "是否启用栏目（可选，缺省保持原值）", example = "true")
		Boolean enabled) {
}
