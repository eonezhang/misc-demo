package cn.tripcrm.cms.server.article.application.dto;

import java.time.Instant;
import java.util.List;

/** 文章详情的读模型：两份状态分列，SEO 同时给出原值与兜底后的有效值，警告不阻止保存。 */
public record ArticleSnapshot(long id, String slug, String title, String summary, String bodyMarkdown,
		String bodyHtml, Long coverMediaId, String coverMediaUrl, String accessPolicy, Long columnId,
		List<TagView> tags, SeoView seo, String publicationState, String reviewState, Instant publishAt,
		boolean hasActiveRevision, boolean slugImmutable, long version, long authorId, String authorUsername,
		String lastModifiedBy, Instant createdAt, Instant updatedAt, SubmissionView submission,
		List<Warning> warnings) {

	public record TagView(Long id, String name) {
	}

	public record SeoView(String title, String description, List<String> keywords, Long shareImageMediaId,
			String effectiveTitle, String effectiveDescription) {
	}

	/** 最近一次提审：撤回或尚未提审时为 null。 */
	public record SubmissionView(Instant submittedAt, Long submittedBy, String submittedByUsername,
			String note) {
	}

	public record Warning(String code, Long mediaId) {
	}
}
