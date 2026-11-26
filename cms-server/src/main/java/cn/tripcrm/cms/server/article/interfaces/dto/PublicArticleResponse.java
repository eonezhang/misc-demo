package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.application.PublicArticleView;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * 站点前台的文章详情。正文字段只在成功返回正文时出现——被遮蔽的响应里既没有 bodyHtml
 * 也没有 bodyMarkdown（不是 null 字段，而是根本不存在），前端因此无法"先拿到再藏起来"。
 */
@Schema(description = "前台公开文章详情响应")
public record PublicArticleResponse(
		@Schema(description = "永久链接 Slug", example = "microservices-evolution")
		String slug,
		@Schema(description = "文章标题", example = "微服务架构演进历程")
		String title,
		@Schema(description = "文章摘要简介")
		String summary,
		@Schema(description = "文章前导预览片段（内容遮蔽时呈现）")
		String preview,
		@Schema(description = "Markdown 格式正文（仅公开可见且无遮蔽时返回）")
		@JsonInclude(JsonInclude.Include.NON_NULL) String bodyMarkdown,
		@Schema(description = "渲染并净化后的 HTML 格式正文（仅公开可见且无遮蔽时返回）")
		@JsonInclude(JsonInclude.Include.NON_NULL) String bodyHtml,
		@Schema(description = "所属栏目编码", example = "tech")
		String columnCode,
		@Schema(description = "所属栏目名称", example = "技术前沿")
		String columnName,
		@Schema(description = "关联的标签列表")
		List<TagView> tags,
		@Schema(description = "上线发布时间 (UTC)")
		Instant publishedAt,
		@Schema(description = "文章原作者用户名", example = "editor_zhang")
		String authorUsername,
		@Schema(description = "文章累计阅读量", example = "1024")
		long views,
		@Schema(description = "访问权限策略（PUBLIC / PROTECTED）", example = "PUBLIC")
		String accessPolicy,
		@Schema(description = "封面图绝对访问 URL")
		String coverMediaUrl,
		@Schema(description = "SEO 元数据")
		SeoView seo) {

	@Schema(description = "文章关联的标签")
	public record TagView(
			@Schema(description = "标签 ID", example = "201")
			Long id,
			@Schema(description = "标签名称", example = "微服务")
			String name) {
	}

	@Schema(description = "SEO 前台渲染元数据")
	public record SeoView(
			@Schema(description = "自定义 SEO 标题")
			String title,
			@Schema(description = "自定义 SEO 描述")
			String description,
			@Schema(description = "关键词列表")
			List<String> keywords,
			@Schema(description = "社交分享图绝对 URL")
			String shareImageUrl,
			@Schema(description = "最终生效的有效 SEO 标题", example = "微服务架构演进历程 | 官方博客")
			String effectiveTitle,
			@Schema(description = "最终生效的有效 SEO 描述", example = "探讨单体到微服务演进权衡")
			String effectiveDescription) {
	}

	public static PublicArticleResponse of(PublicArticleView view) {
		return new PublicArticleResponse(view.slug(), view.title(), view.summary(), view.preview(),
				view.bodyMarkdown(), view.bodyHtml(), view.columnCode(), view.columnName(),
				view.tags().stream().map(tag -> new TagView(tag.id(), tag.name())).toList(),
				view.publishedAt(), view.authorUsername(), view.views(), view.accessPolicy(),
				view.coverMediaUrl(),
				new SeoView(view.seo().title(), view.seo().description(), view.seo().keywords(),
						view.seo().shareImageUrl(), view.seo().effectiveTitle(),
						view.seo().effectiveDescription()));
	}
}
