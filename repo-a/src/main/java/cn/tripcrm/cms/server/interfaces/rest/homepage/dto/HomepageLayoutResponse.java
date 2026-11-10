package cn.tripcrm.cms.server.interfaces.rest.homepage.dto;

import cn.tripcrm.cms.server.application.homepage.HomepageLayoutView;

import java.time.Instant;
import java.util.List;

/** 后台读取/写入首页版式的响应：模块保序，精选模块保留文章顺序与横幅标记。 */
public record HomepageLayoutResponse(long version, Instant updatedAt, List<Module> modules) {

	public record Module(String type, Integer size, String columnCode, Boolean includeChildren,
			List<Article> articles) {
	}

	public record Article(Long articleId, boolean banner) {
	}

	public static HomepageLayoutResponse of(HomepageLayoutView view) {
		return new HomepageLayoutResponse(view.version(), view.updatedAt(),
				view.modules().stream()
						.map(module -> new Module(module.type(), module.size(), module.columnCode(),
								module.includeChildren(),
								module.articles() == null ? null : module.articles().stream()
										.map(article -> new Article(article.articleId(), article.banner()))
										.toList()))
						.toList());
	}
}
