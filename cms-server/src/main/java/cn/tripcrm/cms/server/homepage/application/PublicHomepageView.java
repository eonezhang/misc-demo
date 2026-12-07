package cn.tripcrm.cms.server.homepage.application;

import cn.tripcrm.cms.server.article.application.dto.PublicArticleListItem;

import java.util.List;

/**
 * 前台首页：按版式顺序给出模块与每模块的卡片。被撤回的文章、被停用的栏目与失败模块
 * 在这一层就被剔除，因此响应里永远不会出现"空模块"。
 */
public record PublicHomepageView(List<ModuleView> modules) {

	public record ModuleView(String type, String columnCode, Boolean includeChildren,
			List<ArticleItem> items) {
	}

	/** banner 只在精选模块里有值，其余模块为 null（响应中不出现该字段）。 */
	public record ArticleItem(PublicArticleListItem article, Boolean banner) {
	}
}
