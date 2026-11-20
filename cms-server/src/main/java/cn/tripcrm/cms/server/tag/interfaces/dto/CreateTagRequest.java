package cn.tripcrm.cms.server.tag.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 创建/复用标签：name 必填，规则（1–30、去首尾空白、大小写不敏感归一）由领域裁定。 */
@Schema(description = "创建或解析标签请求")
public record CreateTagRequest(
		@Schema(description = "标签名称（1-30字符，大小写归一）", example = "Spring Boot", requiredMode = Schema.RequiredMode.REQUIRED)
		String name) {
}
