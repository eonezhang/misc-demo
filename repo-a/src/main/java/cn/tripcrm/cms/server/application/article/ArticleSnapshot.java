package cn.tripcrm.cms.server.application.article;

import java.time.Instant;
import java.util.List;

/** 文章详情的读模型：两份状态分列，SEO 同时给出原值与兜底后的有效值，警告不阻止保存。 */
public record ArticleSnapshot(long id, String slug, String title, String summary, String bodyMarkdown,
		String bodyHtml, Long coverMediaId, String accessPolicy, Long columnId, List<TagView> tags,
		SeoView seo, String publicationState, String reviewState, long version, long authorId,
		String lastModifiedBy, Instant createdAt, Instant updatedAt, List<Warning> warnings) {

	public record TagView(Long id, String name) {
	}

	public record SeoView(String title, String description, List<String> keywords, Long shareImageMediaId,
			String effectiveTitle, String effectiveDescription) {
	}

	public record Warning(String code, Long mediaId) {
	}
}
