package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import java.util.List;

/**
 * 保存草稿的请求体：携带 expectedVersion（不用 If-Match，便于非浏览器消费者）。
 * tagNames 为 null 表示不动标签，空数组表示摘掉全部标签；slug 为 null 表示保留现有永久链接，
 * 其余内容字段为 null 表示清空。
 */
public record UpdateArticleRequest(Long expectedVersion, String title, String slug, Long columnId,
		List<String> tagNames, String summary, String bodyMarkdown, Long coverMediaId,
		String accessPolicy, ArticleSeoRequest seo) implements ArticleRequestCommand {
}
