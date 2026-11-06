package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.article.PublicArticleQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站点前台的文章详情：匿名、无会话、无 cookie，路径带站点段由 PublicSiteFilter 做站点闸门；
 * 站点停用、文章未上线、已撤回或已软删一律 404。永久链接由 slug 定位，不含栏目。
 */
@RestController
public class PublicArticleController {

	private final PublicArticleQuery articles;

	public PublicArticleController(PublicArticleQuery articles) {
		this.articles = articles;
	}

	@GetMapping("/api/public/sites/{siteCode}/articles/{slug}")
	public PublicArticleResponse article(@PathVariable String slug) {
		return PublicArticleResponse.of(articles.detail(slug));
	}
}
