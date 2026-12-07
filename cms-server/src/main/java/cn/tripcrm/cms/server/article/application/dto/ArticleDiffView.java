package cn.tripcrm.cms.server.article.application.dto;

import cn.tripcrm.cms.server.article.domain.ArticleRevisionDiff;

import java.time.Instant;
import java.util.List;

/** 版本差异的应用层读模型：两份内容版本、双方版本号与领域算出的结构化差异。 */
public record ArticleDiffView(long articleId, String publicationType, ContentVersion baseline,
		ContentVersion revision, Long publishedVersion, long revisionVersion, ArticleRevisionDiff diff) {

	/** 线上版本与活动 Revision 共用的内容形状；只适用于自己那一侧的可选字段留空。 */
	public record ContentVersion(Long id, long version, String title, String slug, String summary,
			String bodyMarkdown, String bodyHtml, Long columnId, String columnName, List<TagView> tags,
			Long coverMediaId, String coverMediaUrl, String accessPolicy, SeoView seo, Long authorId,
			String authorUsername, String lastModifiedBy, Instant lastModifiedAt, Long revisionId,
			String reviewState, Instant publishAt, Instant pendingPublishAt, String publicationType,
			String lastModifiedByUsername, Instant publishedAt) {
	}

	public record TagView(Long id, String name) {
	}

	public record SeoView(String title, String description, List<String> keywords,
			Long shareImageMediaId, String effectiveTitle, String effectiveDescription) {
	}
}
