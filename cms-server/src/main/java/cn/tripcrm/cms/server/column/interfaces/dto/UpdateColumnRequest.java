package cn.tripcrm.cms.server.column.interfaces.dto;

import cn.tripcrm.cms.server.column.domain.Column;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 更新栏目：expectedVersion 必填；code 与 name 必填，sortOrder 与 enabled 缺省保持现值。
 * 层级归属不在更新范围内：栏目不支持改挂父栏目。
 */
@Schema(description = "更新栏目请求")
public record UpdateColumnRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本号一致）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "栏目编码", example = "tech", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.CODE_REQUIRED}")
		@Size(min = Column.MIN_CODE_LENGTH, max = Column.MAX_CODE_LENGTH, message = "{validation.CODE_INVALID_FORMAT}")
		@Pattern(regexp = Column.CODE_REGEX, message = "{validation.CODE_INVALID_FORMAT}")
		String code,
		@Schema(description = "栏目显示名称", example = "技术前沿", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.NAME_REQUIRED}")
		@Size(max = Column.MAX_NAME_LENGTH, message = "{validation.NAME_TOO_LONG}")
		String name,
		@Schema(description = "排序权重（可选，缺省保持原值）", example = "10")
		Integer sortOrder,
		@Schema(description = "是否启用栏目（可选，缺省保持原值）", example = "true")
		Boolean enabled) {

	public UpdateColumnRequest {
		code = code == null ? null : code.strip();
		name = name == null ? null : name.strip();
	}
}
