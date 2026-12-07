package cn.tripcrm.cms.server.article.application.dto;

import java.util.List;

/** 一页列表项与全部匹配数；分页包装在接口层统一成 PageResponse。 */
public record PublicArticlePage(List<PublicArticleListItem> items, long total) {

	public PublicArticlePage {
		items = List.copyOf(items);
	}
}
