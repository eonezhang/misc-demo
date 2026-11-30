package cn.tripcrm.cms.server.wechat.interfaces.dto;

import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "公众号远程文章列表查询参数")
public record WechatRemoteArticleQueryParams(
		@Schema(description = "来源：DRAFT（草稿箱）或 PUBLISHED（已发布）", example = "DRAFT",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.WECHAT_IMPORT_SOURCE_REQUIRED}")
		@OneOf(values = {"DRAFT", "PUBLISHED"}, ignoreCase = false, allowBlank = false,
				message = "{validation.WECHAT_IMPORT_SOURCE_INVALID}")
		String source,

		@Schema(description = "页码（从 0 开始）", example = "0", defaultValue = "0")
		@Min(value = 0, message = "{validation.PAGE_OUT_OF_RANGE}")
		Integer page,

		@Schema(description = "每页大小（1-20，微信 batchget 上限 20）", example = "20", defaultValue = "20")
		@Min(value = 1, message = "{validation.SIZE_OUT_OF_RANGE}")
		@Max(value = 20, message = "{validation.WECHAT_REMOTE_PAGE_SIZE_OUT_OF_RANGE}")
		Integer size
) {
	public WechatRemoteArticleQueryParams {
		page = page == null ? 0 : page;
		size = size == null ? 20 : size;
	}
}
