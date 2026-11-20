package cn.tripcrm.cms.server.homepage.interfaces.dto;

import cn.tripcrm.cms.server.article.interfaces.dto.PublicArticleSummaryResponse;
import cn.tripcrm.cms.server.homepage.application.PublicHomepageView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 前台首页：模块按版式顺序排列，每项的字段与列表项完全一致（精选项额外带 banner）。
 * 空模块不会出现在响应里，因此前端不需要处理"有模块但没有内容"的分支。
 */
@Schema(description = "前台首页内容聚合响应")
public record PublicHomepageResponse(
		@Schema(description = "聚合后的模块列表（保序渲染，空模块已自动剔除）")
		List<Module> modules) {

	@Schema(description = "前台首页模块内容")
	public record Module(
			@Schema(description = "模块类型代码（如 FEATURED、COLUMN_LATEST 等）", example = "FEATURED")
			String type,
			@Schema(description = "关联的栏目编码", example = "tech")
			String columnCode,
			@Schema(description = "是否包含子栏目文章", example = "true")
			Boolean includeChildren,
			@Schema(description = "该模块聚合展示的文章卡片列表")
			List<PublicArticleSummaryResponse> items) {
	}

	public static PublicHomepageResponse of(PublicHomepageView view) {
		return new PublicHomepageResponse(view.modules().stream()
				.map(module -> new Module(module.type(), module.columnCode(), module.includeChildren(),
						module.items().stream()
								.map(item -> PublicArticleSummaryResponse.of(item.article(), item.banner()))
								.toList()))
				.toList());
	}
}
