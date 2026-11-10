package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import cn.tripcrm.cms.server.application.article.PublicArticleListItem;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * 列表项与首页模块项共用的响应形状（spec §API 契约固定字段）。
 * banner 只在首页精选模块出现；列表响应里该字段不存在，因此前端可以按同一个卡片组件渲染。
 */
public record PublicArticleSummaryResponse(String slug, String title, String summary, String columnCode,
		List<TagView> tags, Instant publishedAt, long views, String accessPolicy, String coverMediaUrl,
		@JsonInclude(JsonInclude.Include.NON_NULL) Boolean banner) {

	public record TagView(Long id, String name) {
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
