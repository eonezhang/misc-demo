package cn.tripcrm.cms.server.homepage.application;

import cn.tripcrm.cms.server.common.cache.ConfigurationCache;
import cn.tripcrm.cms.server.common.concurrent.BoundedFanOut;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayout;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayoutRepository;
import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
import cn.tripcrm.cms.server.site.domain.Site;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Semaphore;

/**
 * 前台首页的聚合读路径：版式走配置类缓存，各模块的摘要取数通过结构化并发（{@link BoundedFanOut}）
 * 在虚拟线程上并行扇出。并发上有两道边界：信号量把同时占用数据库连接的任务压到 8 个以内，
 * 截止时间负责取消超时任务；任一模块失败只跳过它自己，整页仍然 200。
 *
 * <p>这里刻意不加事务：父线程若握着数据库连接等待子任务，会在大并发下把连接池锁死。
 */
@Component
public class PublicHomepageAggregation {

	private static final Logger LOGGER = LoggerFactory.getLogger(PublicHomepageAggregation.class);

	/** 同时读库的模块数上限；模块再多也只是排队，不会把 20 条连接一次占满。 */
	private static final int MAX_CONCURRENT_MODULE_READS = 8;

	private final HomepageLayoutRepository layouts;
	private final HomepageModuleRenderer renderer;
	private final ConfigurationCache cache;
	private final Duration aggregationTimeout;
	private final Semaphore modulePermits = new Semaphore(MAX_CONCURRENT_MODULE_READS);

	public PublicHomepageAggregation(HomepageLayoutRepository layouts, HomepageModuleRenderer renderer,
			ConfigurationCache cache, HomepageProperties properties) {
		this.layouts = layouts;
		this.renderer = renderer;
		this.cache = cache;
		this.aggregationTimeout = properties.aggregationTimeout();
	}

	public PublicHomepageView forSite(Site site) {
		HomepageLayout layout = cache.read(ConfigurationCache.Region.HOMEPAGE_LAYOUT, site.id(),
				() -> layouts.findBySite(site.id()).orElseGet(() -> HomepageLayout.empty(site.id())));
		if (layout.modules().isEmpty()) {
			return new PublicHomepageView(List.of());
		}
		List<Callable<PublicHomepageView.ModuleView>> tasks = layout.modules().stream()
				.map(module -> (Callable<PublicHomepageView.ModuleView>) () -> renderer.render(site, module))
				.toList();
		List<BoundedFanOut.Outcome<PublicHomepageView.ModuleView>> outcomes;
		try {
			outcomes = BoundedFanOut.runAll("homepage-aggregation", tasks, aggregationTimeout, modulePermits);
		} catch (InterruptedException _) {
			Thread.currentThread().interrupt();
			LOGGER.warn("homepage aggregation for site {} was interrupted; returning no modules",
					site.siteCode());
			return new PublicHomepageView(List.of());
		}
		return new PublicHomepageView(collectCompletedModules(site, layout.modules(), outcomes));
	}

	private List<PublicHomepageView.ModuleView> collectCompletedModules(Site site,
			List<HomepageModule> layoutModules,
			List<BoundedFanOut.Outcome<PublicHomepageView.ModuleView>> outcomes) {
		List<PublicHomepageView.ModuleView> modules = new ArrayList<>();
		for (int index = 0; index < outcomes.size(); index++) {
			HomepageModule module = layoutModules.get(index);
			switch (outcomes.get(index)) {
				case BoundedFanOut.Outcome.Succeeded<PublicHomepageView.ModuleView>(var view) -> {
					if (view != null && !view.items().isEmpty()) {
						modules.add(view);
					}
				}
				case BoundedFanOut.Outcome.TimedOut<PublicHomepageView.ModuleView> _ ->
						LOGGER.warn("homepage module {} of site {} missed the aggregation deadline and was skipped",
								module.type(), site.siteCode());
				case BoundedFanOut.Outcome.Failed<PublicHomepageView.ModuleView>(var cause) ->
						LOGGER.warn("homepage module {} of site {} failed and was skipped",
								module.type(), site.siteCode(), cause);
			}
		}
		return modules;
	}
}
