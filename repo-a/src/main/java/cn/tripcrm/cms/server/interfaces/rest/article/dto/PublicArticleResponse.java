package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import cn.tripcrm.cms.server.application.article.PublicArticleView;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * 站点前台的文章详情。正文字段只在成功返回正文时出现——被遮蔽的响应里既没有 bodyHtml
 * 也没有 bodyMarkdown（不是 null 字段，而是根本不存在），前端因此无法"先拿到再藏起来"。
 */
public record PublicArticleResponse(String slug, String title, String summary, String preview,
		@JsonInclude(JsonInclude.Include.NON_NULL) String bodyMarkdown,
		@JsonInclude(JsonInclude.Include.NON_NULL) String bodyHtml,
		String columnCode, String columnName, List<TagView> tags, Instant publishedAt, long views,
		String accessPolicy, String coverMediaUrl, SeoView seo) {

	public record TagView(Long id, String name) {
	}

	public record SeoView(String title, String description, List<String> keywords, String shareImageUrl,
			String effectiveTitle, String effectiveDescription) {
	}

	public static PublicArticleResponse of(PublicArticleView view) {
		return new PublicArticleResponse(view.slug(), view.title(), view.summary(), view.preview(),
				view.bodyMarkdown(), view.bodyHtml(), view.columnCode(), view.columnName(),
				view.tags().stream().map(tag -> new TagView(tag.id(), tag.name())).toList(),
				view.publishedAt(), view.views(), view.accessPolicy(), view.coverMediaUrl(),
				new SeoView(view.seo().title(), view.seo().description(), view.seo().keywords(),
						view.seo().shareImageUrl(), view.seo().effectiveTitle(),
						view.seo().effectiveDescription()));
	}
}
