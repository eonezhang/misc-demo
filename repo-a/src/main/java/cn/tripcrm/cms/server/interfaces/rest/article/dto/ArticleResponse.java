package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import cn.tripcrm.cms.server.application.article.ArticleSnapshot;

import java.time.Instant;
import java.util.List;

/** 文章详情的 HTTP 形状：两份状态分列，SEO 同时给出原值与兜底后的有效值。 */
public record ArticleResponse(long id, String slug, String title, String summary, String bodyMarkdown,
		String bodyHtml, Long coverMediaId, String accessPolicy, Long columnId, List<TagView> tags,
		SeoView seo, String publicationState, String reviewState, Instant publishAt, long version,
		long authorId, String lastModifiedBy, Instant createdAt, Instant updatedAt,
		SubmissionView submission, List<WarningView> warnings) {

	public record TagView(Long id, String name) {
	}

	public record SeoView(String title, String description, List<String> keywords, Long shareImageMediaId,
			String effectiveTitle, String effectiveDescription) {
	}

	public record SubmissionView(Instant submittedAt, Long submittedBy, String submittedByUsername,
			String note) {
	}

	public record WarningView(String code, Long mediaId) {
	}

	public static ArticleResponse of(ArticleSnapshot snapshot) {
		return new ArticleResponse(snapshot.id(), snapshot.slug(), snapshot.title(), snapshot.summary(),
				snapshot.bodyMarkdown(), snapshot.bodyHtml(), snapshot.coverMediaId(),
				snapshot.accessPolicy(), snapshot.columnId(),
				snapshot.tags().stream().map(tag -> new TagView(tag.id(), tag.name())).toList(),
				new SeoView(snapshot.seo().title(), snapshot.seo().description(),
						snapshot.seo().keywords(), snapshot.seo().shareImageMediaId(),
						snapshot.seo().effectiveTitle(), snapshot.seo().effectiveDescription()),
				snapshot.publicationState(), snapshot.reviewState(), snapshot.publishAt(),
				snapshot.version(), snapshot.authorId(), snapshot.lastModifiedBy(), snapshot.createdAt(),
				snapshot.updatedAt(), submissionView(snapshot.submission()),
				snapshot.warnings().stream().map(w -> new WarningView(w.code(), w.mediaId())).toList());
	}

	private static SubmissionView submissionView(ArticleSnapshot.SubmissionView submission) {
		return submission == null ? null
				: new SubmissionView(submission.submittedAt(), submission.submittedBy(),
						submission.submittedByUsername(), submission.note());
	}
}
