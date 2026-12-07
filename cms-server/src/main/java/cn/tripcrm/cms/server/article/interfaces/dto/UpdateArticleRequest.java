package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 保存草稿的请求体：携带 expectedVersion（不用 If-Match，便于非浏览器消费者）。
 * tagNames 为 null 表示不动标签，空数组表示摘掉全部标签；slug 为 null 表示保留现有永久链接，
 * 其余内容字段为 null 表示清空。
 */
@Schema(description = "保存/更新文章草稿请求")
public record UpdateArticleRequest(
		@Schema(description = "期望的当前版本号（乐观锁，必须与当前版本一致）", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "文章标题", example = "微服务架构演进历程（修订版）", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "{validation.TITLE_REQUIRED}")
		@Size(max = ArticleContent.MAX_TITLE_LENGTH, message = "{validation.TITLE_TOO_LONG}")
		String title,
		@Schema(description = "永久链接 Slug（传入 null 表示保持原 slug）", example = "microservices-evolution")
		@Size(min = Article.MIN_SLUG_LENGTH, max = Article.MAX_SLUG_LENGTH, message = "{validation.SLUG_INVALID_FORMAT}")
		@Pattern(regexp = Article.SLUG_REGEX, message = "{validation.SLUG_INVALID_FORMAT}")
		String slug,
		@Schema(description = "所属栏目 ID", example = "101")
		Long columnId,
		@Schema(description = "关联的标签名称列表（null 表示不修改，空数组表示清空标签）", example = "[\"架构\", \"微服务\", \"云原生\"]")
		List<String> tagNames,
		@Schema(description = "文章摘要简介", example = "本文探讨单体架构向微服务解耦演进的关键拐点与实战权衡。")
		String summary,
		@Schema(description = "Markdown 格式文章正文", example = "# 引言\n随着业务规模的不断膨胀...")
		@Size(max = ArticleContent.MAX_BODY_LENGTH, message = "{validation.BODY_TOO_LONG}")
		String bodyMarkdown,
		@Schema(description = "封面图片媒体 ID", example = "3001")
		Long coverMediaId,
		@Schema(description = "访问权限策略（FREE / SUBSCRIBED）", example = "FREE")
		@OneOf(values = {"FREE", "SUBSCRIBED"}, message = "{validation.ACCESS_POLICY_INVALID}")
		String accessPolicy,
		@Schema(description = "SEO 自定义配置")
		@Valid
		ArticleSeoRequest seo) {

	public UpdateArticleRequest {
		title = title == null ? null : title.strip();
		slug = (slug == null || slug.isBlank()) ? null : slug.strip();
	}
}
