package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.application.ArticleSnapshot;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** 文章详情的 HTTP 形状：两份状态分列，SEO 同时给出原值与兜底后的有效值。 */
@Schema(description = "后台文章完整明细响应")
public record ArticleResponse(
		@Schema(description = "文章 ID", example = "1001")
		long id,
		@Schema(description = "永久链接 Slug", example = "microservices-evolution")
		String slug,
		@Schema(description = "文章标题", example = "微服务架构演进历程")
		String title,
		@Schema(description = "文章摘要", example = "探讨单体到微服务演进权衡")
		String summary,
		@Schema(description = "Markdown 源码正文")
		String bodyMarkdown,
		@Schema(description = "渲染并净化后的 HTML 正文")
		String bodyHtml,
		@Schema(description = "封面图媒体 ID", example = "3001")
		Long coverMediaId,
		@Schema(description = "封面图完整访问 URL（未配置媒体前缀或未设封面时为 null）")
		String coverMediaUrl,
		@Schema(description = "访问权限策略（FREE / SUBSCRIBED）", example = "FREE")
		String accessPolicy,
		@Schema(description = "所属栏目 ID", example = "101")
		Long columnId,
		@Schema(description = "关联的标签列表")
		List<TagView> tags,
		@Schema(description = "SEO 配置与兜底有效值")
		SeoView seo,
		@Schema(description = "线上发布状态（NOT_PUBLISHED：未上线，PUBLISHED：已上线，WITHDRAWN：已撤回）", example = "PUBLISHED")
		String publicationState,
		@Schema(description = "审核流程状态（DRAFT：草稿，IN_REVIEW：审核中，APPROVED：已通过，REJECTED：已打回）", example = "APPROVED")
		String reviewState,
		@Schema(description = "预约发布时间 (UTC)，为空表示即时上线或未排期")
		Instant publishAt,
		@Schema(description = "是否存在尚未生效的活动 Revision（草稿、待审、被打回或已批准待预约生效）", example = "true")
		boolean hasActiveRevision,
		@Schema(description = "永久链接 Slug 当前是否因已上线而锁定不可修改", example = "false")
		boolean slugImmutable,
		@Schema(description = "当前版本号（乐观锁，修改时作为 expectedVersion 提交）", example = "1")
		long version,
		@Schema(description = "作者员工账号 ID", example = "1001")
		long authorId,
		@Schema(description = "作者用户名", example = "author_zhang")
		String authorUsername,
		@Schema(description = "最后修改人用户名", example = "author_zhang")
		String lastModifiedBy,
		@Schema(description = "创建时间 (UTC)")
		Instant createdAt,
		@Schema(description = "最后修改时间 (UTC)")
		Instant updatedAt,
		@Schema(description = "最近一次提审信息快照")
		SubmissionView submission,
		@Schema(description = "正文/封面引用的资源告警列表（如引用了他站媒体或已删除媒体）")
		List<WarningView> warnings) {

	@Schema(description = "文章关联的标签快照")
	public record TagView(
			@Schema(description = "标签 ID", example = "201")
			Long id,
			@Schema(description = "标签名称", example = "微服务")
			String name) {
	}

	@Schema(description = "文章 SEO 配置明细")
	public record SeoView(
			@Schema(description = "作者配置的 SEO 标题")
			String title,
			@Schema(description = "作者配置的 SEO 描述")
			String description,
			@Schema(description = "作者配置的关键词列表")
			List<String> keywords,
			@Schema(description = "作者配置的社交分享图媒体 ID")
			Long shareImageMediaId,
			@Schema(description = "最终生效的有效 SEO 标题（兜底后）", example = "微服务架构演进历程 | 官方博客")
			String effectiveTitle,
			@Schema(description = "最终生效的有效 SEO 描述（兜底后）", example = "探讨单体到微服务演进权衡")
			String effectiveDescription) {
	}

	@Schema(description = "提审信息")
	public record SubmissionView(
			@Schema(description = "提审时间 (UTC)")
			Instant submittedAt,
			@Schema(description = "提审人员工 ID", example = "1001")
			Long submittedBy,
			@Schema(description = "提审人用户名", example = "author_zhang")
			String submittedByUsername,
			@Schema(description = "提审附带说明备注")
			String note) {
	}

	@Schema(description = "资源引用告警")
	public record WarningView(
			@Schema(description = "告警代码（如 CROSS_SITE_MEDIA、DELETED_MEDIA）", example = "CROSS_SITE_MEDIA")
			String code,
			@Schema(description = "关联的媒体资源 ID", example = "3001")
			Long mediaId) {
	}

	public static ArticleResponse of(ArticleSnapshot snapshot) {
		return new ArticleResponse(snapshot.id(), snapshot.slug(), snapshot.title(), snapshot.summary(),
				snapshot.bodyMarkdown(), snapshot.bodyHtml(), snapshot.coverMediaId(),
				snapshot.coverMediaUrl(), snapshot.accessPolicy(), snapshot.columnId(),
				snapshot.tags().stream().map(tag -> new TagView(tag.id(), tag.name())).toList(),
				new SeoView(snapshot.seo().title(), snapshot.seo().description(),
						snapshot.seo().keywords(), snapshot.seo().shareImageMediaId(),
						snapshot.seo().effectiveTitle(), snapshot.seo().effectiveDescription()),
				snapshot.publicationState(), snapshot.reviewState(), snapshot.publishAt(),
				snapshot.hasActiveRevision(), snapshot.slugImmutable(),
				snapshot.version(), snapshot.authorId(), snapshot.authorUsername(), snapshot.lastModifiedBy(), snapshot.createdAt(),
				snapshot.updatedAt(), submissionView(snapshot.submission()),
				snapshot.warnings().stream().map(w -> new WarningView(w.code(), w.mediaId())).toList());
	}

	private static SubmissionView submissionView(ArticleSnapshot.SubmissionView submission) {
		return submission == null ? null
				: new SubmissionView(submission.submittedAt(), submission.submittedBy(),
						submission.submittedByUsername(), submission.note());
	}
}
