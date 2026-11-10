package cn.tripcrm.cms.server.interfaces.rest.article;

import cn.tripcrm.cms.server.application.article.InvalidPublicArticleQueryException;
import cn.tripcrm.cms.server.application.article.PublicArticleListQuery;
import cn.tripcrm.cms.server.application.article.PublicArticlePage;
import cn.tripcrm.cms.server.application.article.PublicArticleQuery;
import cn.tripcrm.cms.server.domain.article.PublishedArticleSort;
import cn.tripcrm.cms.server.interfaces.rest.common.dto.PageResponse;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.PublicArticleResponse;
import cn.tripcrm.cms.server.interfaces.rest.article.dto.PublicArticleSummaryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站点前台的文章详情：匿名、无会话、无 cookie，路径带站点段由 PublicSiteFilter 做站点闸门；
 * 站点停用、文章未上线、已撤回或已软删一律 404。永久链接由 slug 定位，不含栏目。
 */
@RestController
public class PublicArticleController {

	private final PublicArticleQuery articles;
	private final PublicArticleListQuery lists;

	public PublicArticleController(PublicArticleQuery articles, PublicArticleListQuery lists) {
		this.articles = articles;
		this.lists = lists;
	}

	/**
	 * 前台列表：分页从 0 起，size 上限 50；sort 只接受 publishedAt / views（{@code -} 前缀为降序）。
	 * 不接受 status 参数——只看得见已上线内容是线上不变式，不是可选过滤项。
	 */
	@GetMapping("/api/public/sites/{siteCode}/articles")
	public PageResponse<PublicArticleSummaryResponse> list(
			@RequestParam(required = false) String columnCode,
			@RequestParam(required = false) String tagSlug,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "-publishedAt") String sort,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return page(lists.list(columnCode, tagSlug, q, sortOf(sort), requirePage(page), requireSize(size)),
				page, size);
	}

	/** 标签聚合页：只列该标签下的已上线文章；停用标签与他站标签一样返回 404。 */
	@GetMapping("/api/public/sites/{siteCode}/tags/{tagSlug}/articles")
	public PageResponse<PublicArticleSummaryResponse> tagArticles(@PathVariable String tagSlug,
			@RequestParam(defaultValue = "-publishedAt") String sort,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return page(lists.list(null, tagSlug, null, sortOf(sort), requirePage(page), requireSize(size)),
				page, size);
	}

	@GetMapping("/api/public/sites/{siteCode}/articles/{slug}")
	public PublicArticleResponse article(@PathVariable String slug) {
		return PublicArticleResponse.of(articles.detail(slug));
	}

	private static PageResponse<PublicArticleSummaryResponse> page(PublicArticlePage result, int page,
			int size) {
		return PageResponse.of(result.items().stream().map(PublicArticleSummaryResponse::of).toList(),
				result.total(), page, size);
	}

	private static int requirePage(int page) {
		if (page < 0) {
			throw new InvalidPublicArticleQueryException("page", "PAGE_OUT_OF_RANGE");
		}
		return page;
	}

	private static int requireSize(int size) {
		if (size < 1 || size > 50) {
			throw new InvalidPublicArticleQueryException("size", "SIZE_OUT_OF_RANGE");
		}
		return size;
	}

	private static PublishedArticleSort sortOf(String sort) {
		return PublishedArticleSort.parse(sort)
				.orElseThrow(() -> new InvalidPublicArticleQueryException("sort", "SORT_NOT_ALLOWED"));
	}
}
