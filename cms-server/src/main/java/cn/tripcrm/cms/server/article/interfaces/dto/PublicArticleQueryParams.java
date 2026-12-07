package cn.tripcrm.cms.server.article.interfaces.dto;

import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSort;
import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 前台文章列表分页检索查询参数。 */
public record PublicArticleQueryParams(
		@Schema(description = "栏目编码过滤", example = "tech")
		String columnCode,
		@Schema(description = "标签 Slug 过滤", example = "spring-boot")
		String tagSlug,
		@Schema(description = "全文检索关键字", example = "微服务")
		String q,
		@Schema(description = "排序字段（支持 -publishedAt、publishedAt、-views、views）", example = "-publishedAt", defaultValue = "-publishedAt")
		@OneOf(values = {"publishedAt", "-publishedAt", "views", "-views"}, ignoreCase = false,
				message = "{validation.SORT_NOT_ALLOWED}")
		String sort,
		@Schema(description = "页码（从 0 开始）", example = "0", defaultValue = "0")
		@Min(value = 0, message = "{validation.PAGE_OUT_OF_RANGE}")
		Integer page,
		@Schema(description = "每页大小（1-50）", example = "20", defaultValue = "20")
		@Min(value = 1, message = "{validation.SIZE_OUT_OF_RANGE}")
		@Max(value = 50, message = "{validation.SIZE_OUT_OF_RANGE}")
		Integer size) {

	public PublicArticleQueryParams {
		sort = (sort == null || sort.isBlank()) ? "-publishedAt" : sort.strip();
		page = page == null ? 0 : page;
		size = size == null ? 20 : size;
	}

	public PublishedArticleSort toSort() {
		return PublishedArticleSort.parse(sort).orElseThrow();
	}
}
