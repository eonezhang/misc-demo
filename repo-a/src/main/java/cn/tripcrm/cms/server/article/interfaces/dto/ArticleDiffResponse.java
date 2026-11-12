package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.application.ArticleDiffView;
import cn.tripcrm.cms.server.article.domain.ArticleRevisionDiff;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * 结构化差异的 HTTP 形状（工单 16）：线上基准与活动 Revision 两份内容快照、
 * 双方版本号，以及字段、标签、正文行级三部分差异。首次发布时 baseline 为 null。
 */
@Schema(description = "文章当前线上版本与活动 Revision 的结构化差异")
public record ArticleDiffResponse(
		@Schema(description = "文章 ID", example = "1001")
		long articleId,
		@Schema(description = "发布场景：INITIAL_PUBLICATION / CONTENT_UPDATE / REPUBLISH", example = "CONTENT_UPDATE")
		String publicationType,
		@Schema(description = "当前线上版本；首次发布时为 null")
		ContentVersionView baseline,
		@Schema(description = "活动 Revision 内容")
		ContentVersionView revision,
		@Schema(description = "线上内容出自的 Revision 版本号；首次发布为 null", example = "3")
		Long publishedVersion,
		@Schema(description = "活动 Revision 版本号", example = "4")
		long revisionVersion,
		@Schema(description = "字段级旧值/新值；线上基准为 null 时旧值一律为 null")
		List<FieldDiffView> fields,
		@Schema(description = "标签新增、移除与当前集合")
		TagDiffView tags,
		@Schema(description = "LF 归一化后的正文行级差异及两份完整 Markdown")
		BodyDiffView body) {

	@JsonInclude(JsonInclude.Include.NON_NULL)
	@Schema(description = "线上版本或活动 Revision 的内容快照；只适用于自己那一侧的字段省略")
	public record ContentVersionView(
			Long id, long version, String title, String slug, String summary, String bodyMarkdown,
			String bodyHtml, Long columnId, String columnName, List<TagView> tags, Long coverMediaId,
			String coverMediaUrl, String accessPolicy, SeoView seo, Long authorId, String authorUsername,
			String lastModifiedBy, Instant lastModifiedAt, Long revisionId, String reviewState,
			Instant publishAt, Instant pendingPublishAt, String publicationType,
			String lastModifiedByUsername, Instant publishedAt) {

		static ContentVersionView of(ArticleDiffView.ContentVersion source) {
			if (source == null) {
				return null;
			}
			return new ContentVersionView(source.id(), source.version(), source.title(), source.slug(),
					source.summary(), source.bodyMarkdown(), source.bodyHtml(), source.columnId(),
					source.columnName(), source.tags().stream()
							.map(tag -> new TagView(tag.id(), tag.name())).toList(),
					source.coverMediaId(), source.coverMediaUrl(), source.accessPolicy(),
					SeoView.of(source.seo()), source.authorId(), source.authorUsername(),
					source.lastModifiedBy(), source.lastModifiedAt(), source.revisionId(),
					source.reviewState(), source.publishAt(), source.pendingPublishAt(),
					source.publicationType(), source.lastModifiedByUsername(), source.publishedAt());
		}
	}

	@Schema(description = "标签引用")
	public record TagView(Long id, String name) {
	}

	@Schema(description = "SEO 原值与兜底有效值")
	public record SeoView(String title, String description, List<String> keywords,
			Long shareImageMediaId, String effectiveTitle, String effectiveDescription) {

		static SeoView of(ArticleDiffView.SeoView source) {
			return source == null ? null
					: new SeoView(source.title(), source.description(), source.keywords(),
							source.shareImageMediaId(), source.effectiveTitle(),
							source.effectiveDescription());
		}
	}

	@Schema(description = "单个字段的旧值与新值")
	public record FieldDiffView(String field, Object oldValue, Object newValue, boolean changed) {
	}

	@Schema(description = "标签差异")
	public record TagDiffView(List<TagView> added, List<TagView> removed, List<TagView> current) {
	}

	@Schema(description = "一段相邻同类行：UNCHANGED / ADDED / REMOVED")
	public record LineDiffView(String kind, List<String> lines) {
	}

	@Schema(description = "正文 Markdown 差异")
	public record BodyDiffView(String baselineMarkdown, String revisionMarkdown,
			List<LineDiffView> lineDiffs) {
	}

	public static ArticleDiffResponse of(ArticleDiffView view) {
		List<FieldDiffView> fields = view.diff().fields().stream()
				.map(field -> new FieldDiffView(field.field(), field.oldValue(), field.newValue(),
						field.changed()))
				.toList();
		TagDiffView tags = new TagDiffView(tagsOf(view.diff().tags().added()),
				tagsOf(view.diff().tags().removed()), tagsOf(view.diff().tags().current()));
		BodyDiffView body = new BodyDiffView(view.diff().body().baselineMarkdown(),
				view.diff().body().revisionMarkdown(), view.diff().body().lineDiffs().stream()
						.map(segment -> new LineDiffView(segment.kind(), segment.lines())).toList());
		return new ArticleDiffResponse(view.articleId(), view.publicationType(),
				ContentVersionView.of(view.baseline()), ContentVersionView.of(view.revision()),
				view.publishedVersion(), view.revisionVersion(), fields, tags, body);
	}

	private static List<TagView> tagsOf(List<ArticleRevisionDiff.TagRef> refs) {
		return refs.stream().map(ref -> new TagView(ref.id(), ref.name())).toList();
	}
}
