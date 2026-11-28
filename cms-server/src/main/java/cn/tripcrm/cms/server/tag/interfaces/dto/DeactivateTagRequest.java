package cn.tripcrm.cms.server.tag.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 停用：expectedVersion 必填。 */
@Schema(description = "停用标签请求")
public record DeactivateTagRequest(
		@Schema(description = "期望的当前版本号（乐观锁）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion) {
}
