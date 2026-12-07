package cn.tripcrm.cms.server.article.application.query;

import cn.tripcrm.cms.server.article.application.assembler.PublicArticleSummaryAssembler;
import cn.tripcrm.cms.server.article.application.dto.PublicArticlePage;
import cn.tripcrm.cms.server.site.application.SiteContext;
import cn.tripcrm.cms.server.tag.application.TagCatalog;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleFilter;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleList;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSort;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnErrorCode;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.tag.domain.Tag;
import cn.tripcrm.cms.server.tag.domain.TagErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 站点前台匿名列表（工单 12）：只读已上线且当前生效的内容，可按栏目、标签与标题模糊筛选，
 * 排序字段只走白名单。列表**没有状态参数**——未上线、待审、被打回、已撤回的文章在任何筛选组合下
 * 都不出现，这是线上不变式而不是可选过滤项。
 *
 * <p>栏目标识与标签标识都在本站范围内解析：他站的栏目/标签与不存在的一模一样，统一 404。
 * 停用栏目不再作为栏目聚合页对外提供（文章本身仍可读），停用标签不再产生新的聚合页入口。
 */
@Service
public class PublicArticleListQuery {

	private final PublishedArticleRepository publishedArticles;
	private final ColumnRepository columns;
	private final TagCatalog tags;
	private final PublicArticleSummaryAssembler assembler;

	public PublicArticleListQuery(PublishedArticleRepository publishedArticles, ColumnRepository columns,
			TagCatalog tags, PublicArticleSummaryAssembler assembler) {
		this.publishedArticles = publishedArticles;
		this.columns = columns;
		this.tags = tags;
		this.assembler = assembler;
	}

	@Transactional(readOnly = true)
	public PublicArticlePage list(String columnCode, String tagSlug, String titleFragment,
			PublishedArticleSort sort, int page, int size) {
		Site site = SiteContext.currentSite();
		List<Long> columnIds = columnIdsOf(site, columnCode);
		Long tagId = tagIdOf(site, tagSlug);
		PublishedArticleList pageResult = publishedArticles.findPublished(site.id(),
				new PublishedArticleFilter(columnIds, tagId, blankToNull(titleFragment), sort,
						(long) page * size, size));
		return new PublicArticlePage(assembler.assemble(site, pageResult.items()), pageResult.total());
	}

	private List<Long> columnIdsOf(Site site, String columnCode) {
		if (columnCode == null || columnCode.isBlank()) {
			return List.of();
		}
		Column column = columns.findByCode(site.id(), columnCode.strip())
				.orElseThrow(() -> new BusinessException(ColumnErrorCode.COLUMN_NOT_FOUND));
		// 栏目聚合页是停用栏目唯一失去的前台入口；文章详情仍然可读。
		if (!column.enabled()) {
			throw new BusinessException(ColumnErrorCode.COLUMN_NOT_FOUND);
		}
		return List.of(column.id());
	}

	private Long tagIdOf(Site site, String tagSlug) {
		if (tagSlug == null || tagSlug.isBlank()) {
			return null;
		}
		Tag tag = tags.findByNormalizedName(site, tagSlug.strip())
				.orElseThrow(() -> new BusinessException(TagErrorCode.TAG_NOT_FOUND));
		// 停用标签仍是历史文章的标签，但不再产生新的聚合页入口。
		if (!tag.enabled()) {
			throw new BusinessException(TagErrorCode.TAG_NOT_FOUND);
		}
		return tag.id();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}
}
