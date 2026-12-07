package cn.tripcrm.cms.server.article.application.dto;

import java.util.List;

/**
 * 保存草稿的一整份输入。创建时 expectedVersion 为空；更新时必须携带它，
 * 冲突由领域版本守卫判定，不做自动合并。
 */
public record ArticleCommand(Long expectedVersion, String title, String slug, Long columnId,
		List<String> tagNames, String summary, String bodyMarkdown, Long coverMediaId,
		String accessPolicy, SeoCommand seo) {

	public record SeoCommand(String title, String description, List<String> keywords, Long shareImageMediaId) {
	}
}
