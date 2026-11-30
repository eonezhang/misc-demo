package cn.tripcrm.cms.server.wechat.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "从公众号导入文章请求")
public record WechatImportRequest(
		@Schema(description = "来源：DRAFT 或 PUBLISHED", example = "DRAFT",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.WECHAT_IMPORT_SOURCE_REQUIRED}")
		@OneOf(values = {"DRAFT", "PUBLISHED"}, ignoreCase = false, allowBlank = false,
				message = "{validation.WECHAT_IMPORT_SOURCE_INVALID}")
		String source,

		@Schema(description = "远程 ID：草稿为 media_id，已发布为 article_id",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.WECHAT_IMPORT_SOURCE_ID_REQUIRED}")
		@Size(min = 8, max = 128, message = "{validation.WECHAT_IMPORT_SOURCE_ID_INVALID}")
		String sourceId,

		@Schema(description = "可选的 CMS slug；缺省生成 wx-<hash>", example = "imported-article")
		@Size(min = Article.MIN_SLUG_LENGTH, max = Article.MAX_SLUG_LENGTH,
				message = "{validation.SLUG_INVALID_FORMAT}")
		@Pattern(regexp = Article.SLUG_REGEX, message = "{validation.SLUG_INVALID_FORMAT}")
		String slug,

		@Schema(description = "可选栏目 ID；必须属于本站", example = "101")
		@Positive(message = "{validation.WECHAT_COLUMN_ID_INVALID}")
		Long columnId,

		@Schema(description = "可选标签名列表", example = "[\"公众号导入\"]")
		@Size(max = 10, message = "{validation.WECHAT_TAG_LIMIT_EXCEEDED}")
		List<String> tagNames
) {
	public WechatImportRequest {
		sourceId = sourceId == null ? null : sourceId.strip();
		slug = (slug == null || slug.isBlank()) ? null : slug.strip();
	}
}
