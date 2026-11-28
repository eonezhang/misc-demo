package cn.tripcrm.cms.server.tag.interfaces.dto;

import cn.tripcrm.cms.server.tag.domain.Tag;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 改名：expectedVersion 必填，name 规则由领域裁定。 */
@Schema(description = "重命名标签请求")
public record RenameTagRequest(
		@Schema(description = "期望的当前版本号（乐观锁）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "新的标签名称", example = "Spring Boot 3", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.NAME_REQUIRED}")
		@Size(max = Tag.MAX_NAME_LENGTH, message = "{validation.NAME_TOO_LONG}")
		String name) {

	public RenameTagRequest {
		name = name == null ? null : name.strip();
	}
}
