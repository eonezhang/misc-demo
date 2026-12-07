package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 新建草稿的请求体：只有 title 是必需的，其余全部可缺省（只填标题也能存下）。 */
@Schema(description = "新建文章草稿请求")
public record CreateArticleRequest(
		@Schema(description = "文章标题", example = "微服务架构演进历程", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.TITLE_REQUIRED}")
		@Size(max = ArticleContent.MAX_TITLE_LENGTH, message = "{validation.TITLE_TOO_LONG}")
		String title,
		@Schema(description = "永久链接 Slug（仅含字母、数字和短横线；缺省时由拼音或哈希生成）", example = "microservices-evolution")
		@Size(min = Article.MIN_SLUG_LENGTH, max = Article.MAX_SLUG_LENGTH, message = "{validation.SLUG_INVALID_FORMAT}")
		@Pattern(regexp = Article.SLUG_REGEX, message = "{validation.SLUG_INVALID_FORMAT}")
		String slug,
		@Schema(description = "所属栏目 ID", example = "101")
		Long columnId,
		@Schema(description = "关联的标签名称列表", example = "[\"架构\", \"微服务\"]")
		List<String> tagNames,
		@Schema(description = "文章摘要简介", example = "本文探讨单体架构向微服务解耦演进的关键拐点与实战权衡。")
		String summary,
		@Schema(description = "Markdown 格式文章正文", example = "# 引言\n随着业务规模的不断膨胀...")
		@Size(max = ArticleContent.MAX_BODY_LENGTH, message = "{validation.BODY_TOO_LONG}")
		String bodyMarkdown,
		@Schema(description = "封面图片媒体 ID", example = "3001")
		Long coverMediaId,
		@Schema(description = "访问权限策略（FREE：公开访问，SUBSCRIBED：订阅可见）", example = "FREE")
		@OneOf(values = {"FREE", "SUBSCRIBED"}, message = "{validation.ACCESS_POLICY_INVALID}")
		String accessPolicy,
		@Schema(description = "SEO 自定义配置")
		@Valid
		ArticleSeoRequest seo) {

	public CreateArticleRequest {
		title = title == null ? null : title.strip();
		slug = (slug == null || slug.isBlank()) ? null : slug.strip();
	}
}
