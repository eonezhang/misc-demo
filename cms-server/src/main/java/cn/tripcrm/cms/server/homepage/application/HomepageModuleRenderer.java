package cn.tripcrm.cms.server.homepage.application;

import cn.tripcrm.cms.server.article.application.dto.PublicArticleListItem;
import cn.tripcrm.cms.server.article.application.assembler.PublicArticleSummaryAssembler;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleFilter;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSort;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSummary;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
import cn.tripcrm.cms.server.site.domain.Site;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** 单个首页模块的数据取数与展示视图组装。 */
@Component
public class HomepageModuleRenderer {

	private final ColumnRepository columns;
	private final PublishedArticleRepository publishedArticles;
	private final PublicArticleSummaryAssembler assembler;

	public HomepageModuleRenderer(ColumnRepository columns, PublishedArticleRepository publishedArticles,
			PublicArticleSummaryAssembler assembler) {
		this.columns = columns;
		this.publishedArticles = publishedArticles;
		this.assembler = assembler;
	}

	public PublicHomepageView.ModuleView render(Site site, HomepageModule module) {
		return switch (module) {
			case HomepageModule.Latest latest -> renderLatest(site, latest);
			case HomepageModule.Column column -> renderColumn(site, column);
			case HomepageModule.Featured featured -> renderFeatured(site, featured);
		};
	}

	private PublicHomepageView.ModuleView renderLatest(Site site, HomepageModule.Latest latest) {
		String columnCode = null;
		List<Long> columnIds = List.of();
		if (latest.columnId() != null) {
			Column column = columns.findInSite(site.id(), latest.columnId()).orElse(null);
			if (column == null || !column.enabled()) {
				return null;
			}
			columnCode = column.code();
			columnIds = List.of(column.id());
		}
		return withItems(site, "LATEST", columnCode, null, summaries(site, columnIds, latest.size()));
	}

	private PublicHomepageView.ModuleView renderColumn(Site site, HomepageModule.Column module) {
		Column column = columns.findInSite(site.id(), module.columnId()).orElse(null);
		if (column == null || !column.enabled()) {
			return null;
		}
		List<Long> columnIds = columnIdsOf(site, column, module.includeChildren());
		return withItems(site, "COLUMN", column.code(), module.includeChildren(),
				summaries(site, columnIds, module.size()));
	}

	private PublicHomepageView.ModuleView renderFeatured(Site site, HomepageModule.Featured module) {
		List<Long> articleIds = module.articles().stream()
				.map(HomepageModule.FeaturedItem::articleId).toList();
		Map<Long, PublishedArticleSummary> published = publishedArticles
				.findPublishedByIds(site.id(), articleIds).stream()
				.collect(Collectors.toMap(PublishedArticleSummary::articleId, Function.identity()));
		// 被撤回、已软删或不存在的文章直接从精选里消失，其余项保持人工顺序。
		List<HomepageModule.FeaturedItem> present = module.articles().stream()
				.filter(item -> published.containsKey(item.articleId()))
				.toList();
		if (present.isEmpty()) {
			return null;
		}
		List<PublishedArticleSummary> ordered = present.stream()
				.map(item -> published.get(item.articleId())).toList();
		List<PublicArticleListItem> cards = assembler.assemble(site, ordered);
		List<PublicHomepageView.ArticleItem> items = IntStream.range(0, present.size())
				.mapToObj(index -> new PublicHomepageView.ArticleItem(cards.get(index),
						present.get(index).banner() ? Boolean.TRUE : null))
				.toList();
		return new PublicHomepageView.ModuleView("FEATURED", null, null, items);
	}

	private List<PublishedArticleSummary> summaries(Site site, List<Long> columnIds, int size) {
		return publishedArticles.findPublished(site.id(),
				new PublishedArticleFilter(columnIds, null, null, PublishedArticleSort.PUBLISHED_AT_DESC,
						0L, size)).items();
	}

	/** 非精选模块的每一项都没有横幅位，banner 因此是 null（响应中不出现该字段）。 */
	private PublicHomepageView.ModuleView withItems(Site site, String type, String columnCode,
			Boolean includeChildren, List<PublishedArticleSummary> summaries) {
		if (summaries.isEmpty()) {
			return null;
		}
		List<PublicHomepageView.ArticleItem> items = assembler.assemble(site, summaries).stream()
				.map(card -> new PublicHomepageView.ArticleItem(card, null))
				.toList();
		return new PublicHomepageView.ModuleView(type, columnCode, includeChildren, items);
	}

	private List<Long> columnIdsOf(Site site, Column column, boolean includeChildren) {
		List<Long> ids = new ArrayList<>();
		ids.add(column.id());
		if (!includeChildren) {
			return List.copyOf(ids);
		}
		Map<Long, List<Column>> byParent = columns.findAllBySite(site.id()).stream()
				.filter(child -> child.parentId() != null)
				.collect(Collectors.groupingBy(Column::parentId, LinkedHashMap::new, Collectors.toList()));
		Deque<Column> pending = new ArrayDeque<>(byParent.getOrDefault(column.id(), List.of()));
		while (!pending.isEmpty()) {
			Column child = pending.removeFirst();
			// 停用子栏目连同它的子树一起不进入聚合：栏目聚合页对停用栏目关闭。
			if (!child.enabled()) {
				continue;
			}
			ids.add(child.id());
			pending.addAll(byParent.getOrDefault(child.id(), List.of()));
		}
		return List.copyOf(ids);
	}
}
