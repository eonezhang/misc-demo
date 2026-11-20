package cn.tripcrm.cms.server.homepage.application;

import java.time.Instant;
import java.util.List;

/** 后台读取的版式：保留 version 与列/文章标识，供编辑器原样回填。 */
public record HomepageLayoutView(long version, Instant updatedAt, List<ModuleView> modules) {

	public record ModuleView(String type, Integer size, String columnCode, Boolean includeChildren,
			List<ArticleView> articles) {
	}

	public record ArticleView(Long articleId, boolean banner) {
	}
}
