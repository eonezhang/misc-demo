package cn.tripcrm.cms.server.tag.interfaces.dto;

import cn.tripcrm.cms.server.tag.domain.Tag;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 创建/复用标签：name 必填，规则（1–30、去首尾空白、大小写不敏感归一）由领域裁定。 */
@Schema(description = "创建或解析标签请求")
public record CreateTagRequest(
		@Schema(description = "标签名称（1-30字符，大小写归一）", example = "Spring Boot", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.NAME_REQUIRED}")
		@Size(max = Tag.MAX_NAME_LENGTH, message = "{validation.NAME_TOO_LONG}")
		String name) {

	public CreateTagRequest {
		name = name == null ? null : name.strip();
	}
}
