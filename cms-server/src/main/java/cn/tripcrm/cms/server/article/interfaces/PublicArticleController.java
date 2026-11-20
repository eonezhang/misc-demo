package cn.tripcrm.cms.server.article.interfaces;

import cn.tripcrm.cms.server.article.application.InvalidPublicArticleQueryException;
import cn.tripcrm.cms.server.article.application.PublicArticleListQuery;
import cn.tripcrm.cms.server.article.application.PublicArticlePage;
import cn.tripcrm.cms.server.article.application.PublicArticleQuery;
import cn.tripcrm.cms.server.article.domain.PublishedArticleSort;
import cn.tripcrm.cms.server.article.interfaces.dto.PublicArticleResponse;
import cn.tripcrm.cms.server.article.interfaces.dto.PublicArticleSummaryResponse;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站点前台的文章详情：匿名、无会话、无 cookie，路径带站点段由 PublicSiteFilter 做站点闸门；
 * 站点停用、文章未上线、已撤回或已软删一律 404。永久链接由 slug 定位，不含栏目。
 */
@Tag(name = "前台-文章浏览", description = "前台文章列表、标签聚合页与文章详情匿名读取")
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
	@Operation(summary = "分页查询前台文章列表", description = "匿名读取已上线的公开文章列表。可按栏目编码、标签 Slug、搜索关键字过滤，按发布时间或阅读量排序。")
	@GetMapping("/api/public/sites/{siteCode}/articles")
	public PageResponse<PublicArticleSummaryResponse> list(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "栏目编码过滤", example = "tech")
			@RequestParam(required = false) String columnCode,
			@Parameter(description = "标签 Slug 过滤", example = "spring-boot")
			@RequestParam(required = false) String tagSlug,
			@Parameter(description = "全文检索关键字", example = "微服务")
			@RequestParam(required = false) String q,
			@Parameter(description = "排序字段（支持 -publishedAt、publishedAt、-views、views）", example = "-publishedAt")
			@RequestParam(defaultValue = "-publishedAt") String sort,
			@Parameter(description = "页码（从 0 开始）", example = "0")
			@RequestParam(defaultValue = "0") int page,
			@Parameter(description = "每页大小（1-50）", example = "20")
			@RequestParam(defaultValue = "20") int size) {
		return page(lists.list(columnCode, tagSlug, q, sortOf(sort), requirePage(page), requireSize(size)),
				page, size);
	}

	/** 标签聚合页：只列该标签下的已上线文章；停用标签与他站标签一样返回 404。 */
	@Operation(summary = "标签文章聚合页", description = "查询指定标签下已上线的文章列表。若标签停用或不存在统一返回 404。")
	@GetMapping("/api/public/sites/{siteCode}/tags/{tagSlug}/articles")
	public PageResponse<PublicArticleSummaryResponse> tagArticles(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "标签 Slug", example = "spring-boot")
			@PathVariable String tagSlug,
			@Parameter(description = "排序字段", example = "-publishedAt")
			@RequestParam(defaultValue = "-publishedAt") String sort,
			@Parameter(description = "页码（从 0 开始）", example = "0")
			@RequestParam(defaultValue = "0") int page,
			@Parameter(description = "每页大小（1-50）", example = "20")
			@RequestParam(defaultValue = "20") int size) {
		return page(lists.list(null, tagSlug, null, sortOf(sort), requirePage(page), requireSize(size)),
				page, size);
	}

	@Operation(summary = "读取前台文章详情", description = "通过 slug 匿名读取文章正文与 SEO 信息。阅读量自动累加。未上线、已撤回或已软删文章返回 404。")
	@GetMapping("/api/public/sites/{siteCode}/articles/{slug}")
	public PublicArticleResponse article(
			@Parameter(description = "站点标识码", example = "tech-blog")
			@PathVariable String siteCode,
			@Parameter(description = "文章永久链接 Slug", example = "microservices-evolution")
			@PathVariable String slug) {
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
