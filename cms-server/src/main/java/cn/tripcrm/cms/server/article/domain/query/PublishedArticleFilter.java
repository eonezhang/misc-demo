package cn.tripcrm.cms.server.article.domain.query;

import java.util.List;
import java.util.Objects;

/**
 * 前台已上线文章列表的查询条件。栏目标识与标签标识已由应用层解析成本站 id；
 * 列表从不接受状态过滤——未上线、待审、被打回、已撤回的内容由仓储层的
 * {@code publication_state = 'PUBLISHED'} 与软删谓词排除，不随参数改变。
 */
public record PublishedArticleFilter(List<Long> columnIds, Long tagId, String titleFragment,
		PublishedArticleSort sort, long offset, int limit) {

	public PublishedArticleFilter {
		columnIds = List.copyOf(Objects.requireNonNull(columnIds, "columnIds"));
		sort = Objects.requireNonNull(sort, "sort");
		if (offset < 0) {
			throw new IllegalArgumentException("offset must not be negative");
		}
		if (limit < 1) {
			throw new IllegalArgumentException("limit must be positive");
		}
	}
}
