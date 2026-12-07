package cn.tripcrm.cms.server.article.domain.query;

import java.util.List;

/** 一页摘要加上全部匹配数；分页形状由接口层统一包成 PageResponse。 */
public record PublishedArticleList(List<PublishedArticleSummary> items, long total) {

	public PublishedArticleList {
		items = List.copyOf(items);
	}
}
