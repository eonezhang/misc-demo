package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.value.SeoMetadata;
import cn.tripcrm.cms.server.article.interfaces.validation.ValidSeoKeywords;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.List;

/** SEO 四项；留空时由领域按固定规则兜底，兜底模板不作为可配字符串暴露。 */
@Schema(description = "文章 SEO 配置请求")
public record ArticleSeoRequest(
		@Schema(description = "自定义 SEO 标题（留空时以文章标题兜底）", example = "Spring Boot 4 实战精粹")
		@Size(max = SeoMetadata.MAX_TITLE_LENGTH, message = "{validation.SEO_TITLE_TOO_LONG}")
		String title,
		@Schema(description = "自定义 SEO 描述（留空时以文章摘要兜底）", example = "深入剖析 Spring Boot 4 新特性与实战最佳实践")
		@Size(max = SeoMetadata.MAX_DESCRIPTION_LENGTH, message = "{validation.SEO_DESCRIPTION_TOO_LONG}")
		String description,
		@Schema(description = "关键词列表（留空时以文章标签名兜底）", example = "[\"Spring Boot\", \"Java 25\", \"后端开发\"]")
		@ValidSeoKeywords
		List<String> keywords,
		@Schema(description = "社交分享卡片图媒体 ID（留空时以文章封面图兜底）", example = "2001")
		Long shareImageMediaId) {

	public ArticleSeoRequest {
		title = title == null ? null : title.strip();
		description = description == null ? null : description.strip();
	}
}
