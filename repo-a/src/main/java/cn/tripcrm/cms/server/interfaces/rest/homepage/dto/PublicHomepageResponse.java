package cn.tripcrm.cms.server.interfaces.rest.homepage.dto;

import cn.tripcrm.cms.server.interfaces.rest.article.dto.PublicArticleSummaryResponse;
import cn.tripcrm.cms.server.application.homepage.PublicHomepageView;

import java.util.List;

/**
 * 前台首页：模块按版式顺序排列，每项的字段与列表项完全一致（精选项额外带 banner）。
 * 空模块不会出现在响应里，因此前端不需要处理"有模块但没有内容"的分支。
 */
public record PublicHomepageResponse(List<Module> modules) {

	public record Module(String type, String columnCode, Boolean includeChildren,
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
