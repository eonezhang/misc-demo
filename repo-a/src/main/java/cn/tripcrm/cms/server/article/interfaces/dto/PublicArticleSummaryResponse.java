package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.application.PublicArticleListItem;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * 列表项与首页模块项共用的响应形状（spec §API 契约固定字段）。
 * banner 只在首页精选模块出现；列表响应里该字段不存在，因此前端可以按同一个卡片组件渲染。
 */
@Schema(description = "前台公开文章卡片摘要项响应")
public record PublicArticleSummaryResponse(
		@Schema(description = "永久链接 Slug", example = "microservices-evolution")
		String slug,
		@Schema(description = "文章标题", example = "微服务架构演进历程")
		String title,
		@Schema(description = "文章摘要简介")
		String summary,
		@Schema(description = "所属栏目编码", example = "tech")
		String columnCode,
		@Schema(description = "关联的标签列表")
		List<TagView> tags,
		@Schema(description = "上线发布时间 (UTC)")
		Instant publishedAt,
		@Schema(description = "文章累计阅读量", example = "1024")
		long views,
		@Schema(description = "访问权限策略（PUBLIC / PROTECTED）", example = "PUBLIC")
		String accessPolicy,
		@Schema(description = "封面图绝对访问 URL")
		String coverMediaUrl,
		@Schema(description = "首页置顶横幅图标记（仅在首页精选模块返回）")
		@JsonInclude(JsonInclude.Include.NON_NULL) Boolean banner) {

	@Schema(description = "文章关联的标签")
	public record TagView(
			@Schema(description = "标签 ID", example = "201")
			Long id,
			@Schema(description = "标签名称", example = "微服务")
			String name) {
	}

	public static PublicArticleSummaryResponse of(PublicArticleListItem item) {
		return of(item, null);
	}

	public static PublicArticleSummaryResponse of(PublicArticleListItem item, Boolean banner) {
		return new PublicArticleSummaryResponse(item.slug(), item.title(), item.summary(),
				item.columnCode(),
				item.tags().stream().map(tag -> new TagView(tag.id(), tag.name())).toList(),
				item.publishedAt(), item.views(), item.accessPolicy(), item.coverMediaUrl(), banner);
	}
}
