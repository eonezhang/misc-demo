package cn.tripcrm.cms.server.homepage.application;

import cn.tripcrm.cms.server.article.application.PublicArticleListItem;
import cn.tripcrm.cms.server.article.application.PublicArticleSummaryAssembler;
import cn.tripcrm.cms.server.common.cache.ConfigurationCache;
import cn.tripcrm.cms.server.article.domain.PublishedArticleFilter;
import cn.tripcrm.cms.server.article.domain.PublishedArticleRepository;
import cn.tripcrm.cms.server.article.domain.PublishedArticleSort;
import cn.tripcrm.cms.server.article.domain.PublishedArticleSummary;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayout;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayoutRepository;
import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
import cn.tripcrm.cms.server.site.domain.Site;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 前台首页的聚合读路径：版式走配置类缓存，各模块的摘要取数并行扇出。
 * 并发上有两道边界：信号量把同时占用数据库连接的任务压到 8 个以内，
 * invokeAll 的截止时间负责取消超时任务；任一模块失败只跳过它自己，整页仍然 200。
 *
 * <p>这里刻意不加事务：父线程若握着数据库连接等待子任务，会在大并发下把连接池锁死。
 */
@Component
public class PublicHomepageAggregation {

	private static final Logger LOGGER = LoggerFactory.getLogger(PublicHomepageAggregation.class);

	/** 同时读库的模块数上限；模块再多也只是排队，不会把 20 条连接一次占满。 */
	private static final int MAX_CONCURRENT_MODULE_READS = 8;

	private final ColumnRepository columns;
	private final PublishedArticleRepository publishedArticles;
	private final HomepageLayoutRepository layouts;
	private final PublicArticleSummaryAssembler assembler;
	private final ConfigurationCache cache;
	private final ExecutorService executor;
	private final Duration aggregationTimeout;
	private final Semaphore modulePermits = new Semaphore(MAX_CONCURRENT_MODULE_READS);

	public PublicHomepageAggregation(ColumnRepository columns,
			PublishedArticleRepository publishedArticles, HomepageLayoutRepository layouts,
			PublicArticleSummaryAssembler assembler, ConfigurationCache cache,
			ExecutorService homepageAggregationExecutor,
			@Value("${cms.homepage.aggregation-timeout:2s}") Duration aggregationTimeout) {
		this.columns = columns;
		this.publishedArticles = publishedArticles;
		this.layouts = layouts;
		this.assembler = assembler;
		this.cache = cache;
		this.executor = homepageAggregationExecutor;
		this.aggregationTimeout = aggregationTimeout;
	}

	public PublicHomepageView forSite(Site site) {
		HomepageLayout layout = cache.read(ConfigurationCache.Region.HOMEPAGE_LAYOUT, site.id(),
				() -> layouts.findBySite(site.id()).orElseGet(() -> HomepageLayout.empty(site.id())));
		if (layout.modules().isEmpty()) {
			return new PublicHomepageView(List.of());
		}
		List<Callable<PublicHomepageView.ModuleView>> tasks = layout.modules().stream()
				.map(module -> (Callable<PublicHomepageView.ModuleView>) () -> {
					modulePermits.acquire();
					try {
						return render(site, module);
					} finally {
						modulePermits.release();
					}
				})
				.toList();
		List<Future<PublicHomepageView.ModuleView>> futures;
		try {
			futures = executor.invokeAll(tasks, aggregationTimeout.toMillis(), TimeUnit.MILLISECONDS);
		} catch (InterruptedException _) {
			Thread.currentThread().interrupt();
			LOGGER.warn("homepage aggregation for site {} was interrupted; returning no modules",
					site.siteCode());
			return new PublicHomepageView(List.of());
		}
		return new PublicHomepageView(collectCompletedModules(site, layout.modules(), futures));
	}

	private List<PublicHomepageView.ModuleView> collectCompletedModules(Site site,
			List<HomepageModule> layoutModules, List<Future<PublicHomepageView.ModuleView>> futures) {
		List<PublicHomepageView.ModuleView> modules = new ArrayList<>();
		for (int index = 0; index < futures.size(); index++) {
			PublicHomepageView.ModuleView view = awaitRenderedModule(
					site, layoutModules.get(index), futures.get(index));
			if (Thread.currentThread().isInterrupted()) {
				break;
			}
			if (view != null && !view.items().isEmpty()) {
				modules.add(view);
			}
		}
		return modules;
	}

	private PublicHomepageView.ModuleView awaitRenderedModule(Site site, HomepageModule module,
			Future<PublicHomepageView.ModuleView> future) {
		if (future.isCancelled()) {
			LOGGER.warn("homepage module {} of site {} missed the aggregation deadline and was skipped",
					module.type(), site.siteCode());
			return null;
		}
		try {
			return future.get();
		} catch (CancellationException _) {
			LOGGER.warn("homepage module {} of site {} was cancelled and skipped",
					module.type(), site.siteCode());
			return null;
		} catch (ExecutionException failure) {
			LOGGER.warn("homepage module {} of site {} failed and was skipped",
					module.type(), site.siteCode(), failure.getCause());
			return null;
		} catch (InterruptedException _) {
			Thread.currentThread().interrupt();
			return null;
		}
	}

	private PublicHomepageView.ModuleView render(Site site, HomepageModule module) {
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
