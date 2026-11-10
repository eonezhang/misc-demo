package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import java.util.List;

/** 新建草稿的请求体：只有 title 是必需的，其余全部可缺省（只填标题也能存下）。 */
public record CreateArticleRequest(String title, String slug, Long columnId, List<String> tagNames,
		String summary, String bodyMarkdown, Long coverMediaId, String accessPolicy, ArticleSeoRequest seo)
		implements ArticleRequestCommand {

	@Override
	public Long expectedVersion() {
		return null;
	}
}
