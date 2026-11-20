package cn.tripcrm.cms.server.homepage.interfaces.dto;

import cn.tripcrm.cms.server.homepage.application.HomepageLayoutView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** 后台读取/写入首页版式的响应：模块保序，精选模块保留文章顺序与横幅标记。 */
@Schema(description = "后台首页版式布局响应")
public record HomepageLayoutResponse(
		@Schema(description = "当前版式版本号（乐观锁）", example = "1")
		long version,
		@Schema(description = "最后修改时间 (UTC)")
		Instant updatedAt,
		@Schema(description = "排版模块列表（严格按渲染顺序排序）")
		List<Module> modules) {

	@Schema(description = "首页版式模块")
	public record Module(
			@Schema(description = "模块类型（FEATURED：精选置顶，COLUMN_LATEST：栏目最新，TIMELINE：时间线）", example = "FEATURED")
			String type,
			@Schema(description = "展示条目数量上限", example = "5")
			Integer size,
			@Schema(description = "关联的栏目编码（仅 COLUMN_LATEST 有效）", example = "tech")
			String columnCode,
			@Schema(description = "是否包含子栏目文章", example = "true")
			Boolean includeChildren,
			@Schema(description = "手动指定的文章条目列表（仅 FEATURED 有效）")
			List<Article> articles) {
	}

	@Schema(description = "精选模块指定的文章项")
	public record Article(
			@Schema(description = "文章 ID", example = "1001")
			Long articleId,
			@Schema(description = "是否作为首页焦点横幅 (Banner) 展示", example = "true")
			boolean banner) {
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
