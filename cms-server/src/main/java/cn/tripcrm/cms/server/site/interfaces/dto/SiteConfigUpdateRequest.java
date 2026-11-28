package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

/**
 * 单键更新：expectedVersion 是必填（用包装类型才能区分"没给"与 0），
 * value 先按 JSON 原样接收，再按键的类型断言。
 */
@Schema(description = "修改单项站点配置请求")
public record SiteConfigUpdateRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本号一致）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "新的配置值（依据配置键类型，可为字符串、布尔、数字、数组或对象）", requiredMode = Schema.RequiredMode.REQUIRED)
		JsonNode value) {
}
