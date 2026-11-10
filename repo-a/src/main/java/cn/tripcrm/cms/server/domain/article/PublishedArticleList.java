package cn.tripcrm.cms.server.domain.article;

import cn.tripcrm.cms.server.interfaces.rest.common.dto.PageResponse;
import java.util.List;

/** 一页摘要加上全部匹配数；分页形状由接口层统一包成 PageResponse。 */
public record PublishedArticleList(List<PublishedArticleSummary> items, long total) {

	public PublishedArticleList {
		items = List.copyOf(items);
	}
}
