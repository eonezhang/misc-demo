package cn.tripcrm.cms.server.column.interfaces.dto;

import cn.tripcrm.cms.server.column.domain.Column;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 创建栏目：code 与 name 必填（规则由领域裁定），parentCode 缺省为顶层，
 * sortOrder 缺省为 0。树只在创建时生长。
 */
@Schema(description = "创建栏目请求")
public record CreateColumnRequest(
		@Schema(description = "栏目唯一标识编码（同站唯一）", example = "tech", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.CODE_REQUIRED}")
		@Size(min = Column.MIN_CODE_LENGTH, max = Column.MAX_CODE_LENGTH, message = "{validation.CODE_INVALID_FORMAT}")
		@Pattern(regexp = Column.CODE_REGEX, message = "{validation.CODE_INVALID_FORMAT}")
		String code,
		@Schema(description = "栏目显示名称", example = "技术前沿", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.NAME_REQUIRED}")
		@Size(max = Column.MAX_NAME_LENGTH, message = "{validation.NAME_TOO_LONG}")
		String name,
		@Schema(description = "父栏目编码（缺省为顶级栏目）", example = "news")
		String parentCode,
		@Schema(description = "排序权重（数值越小排序越靠前，缺省为 0）", example = "10")
		Integer sortOrder) {

	public CreateColumnRequest {
		code = code == null ? null : code.strip();
		name = name == null ? null : name.strip();
	}
}
