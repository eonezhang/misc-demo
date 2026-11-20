package cn.tripcrm.cms.server.tag.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 改名：expectedVersion 必填，name 规则由领域裁定。 */
@Schema(description = "重命名标签请求")
public record RenameTagRequest(
		@Schema(description = "期望的当前版本号（乐观锁）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		Long expectedVersion,
		@Schema(description = "新的标签名称", example = "Spring Boot 3", requiredMode = Schema.RequiredMode.REQUIRED)
		String name) {
}
