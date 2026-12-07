package cn.tripcrm.cms.server.homepage.application;

import cn.tripcrm.cms.server.article.application.dto.PublicArticleListItem;
import cn.tripcrm.cms.server.common.cache.ConfigurationCache;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayout;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayoutRepository;
import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
import cn.tripcrm.cms.server.site.domain.Site;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class PublicHomepageAggregationTest {

	private static final Instant NOW = Instant.parse("2026-11-28T00:00:00Z");
	private static final Site SITE = new Site(1L, "tech-blog", "Tech Blog", true, NOW);

	@Test
	void skipsTimedOutAndFailedModulesWhileKeepingSuccessfulOnes() {
		HomepageLayout layout = new HomepageLayout(1L, SITE.id(), List.of(
				new HomepageModule.Latest(5, null),
				new HomepageModule.Column(10L, 5, true),
				new HomepageModule.Column(20L, 5, false)),
				1L, 1L, NOW);
		HomepageLayoutRepository repo = stubRepo(layout);
		HomepageModuleRenderer renderer = new HomepageModuleRenderer(null, null, null) {
			@Override
			public PublicHomepageView.ModuleView render(Site site, HomepageModule module) {
				if (module instanceof HomepageModule.Column col) {
					if (col.columnId() == 10L) {
						try {
							Thread.sleep(Duration.ofSeconds(5));
						} catch (InterruptedException interrupted) {
							Thread.currentThread().interrupt();
							throw new IllegalStateException("interrupted", interrupted);
						}
					}
					if (col.columnId() == 20L) {
						throw new IllegalStateException("db error");
					}
				}
				return new PublicHomepageView.ModuleView("LATEST", null, null,
						List.of(new PublicHomepageView.ArticleItem(sampleArticle("fast-post"), null)));
			}
		};

		PublicHomepageAggregation aggregation = new PublicHomepageAggregation(
				repo, renderer, noOpCache(), new HomepageProperties(Duration.ofMillis(150)));

		PublicHomepageView view = aggregation.forSite(SITE);
		assertThat(view.modules()).hasSize(1);
		assertThat(view.modules().getFirst().type()).isEqualTo("LATEST");
		assertThat(view.modules().getFirst().items().getFirst().article().slug()).isEqualTo("fast-post");
	}

	@Test
	void capsConcurrentModuleReadsAtEightAcrossLargeLayouts() {
		List<HomepageModule> twelveModules = IntStream.range(0, 12)
				.mapToObj(i -> (HomepageModule) new HomepageModule.Column(100L + i, 5, false))
				.toList();
		HomepageLayout layout = new HomepageLayout(1L, SITE.id(), twelveModules, 1L, 1L, NOW);
		AtomicInteger active = new AtomicInteger();
		AtomicInteger peak = new AtomicInteger();
		HomepageModuleRenderer renderer = new HomepageModuleRenderer(null, null, null) {
			@Override
			public PublicHomepageView.ModuleView render(Site site, HomepageModule module) {
				int current = active.incrementAndGet();
				peak.accumulateAndGet(current, Math::max);
				try {
					Thread.sleep(Duration.ofMillis(50));
					return new PublicHomepageView.ModuleView("COLUMN",
							"col-" + ((HomepageModule.Column) module).columnId(), false,
							List.of(new PublicHomepageView.ArticleItem(sampleArticle("a"), null)));
				} catch (InterruptedException interrupted) {
					Thread.currentThread().interrupt();
					return null;
				} finally {
					active.decrementAndGet();
				}
			}
		};

		PublicHomepageAggregation aggregation = new PublicHomepageAggregation(
				stubRepo(layout), renderer, noOpCache(), new HomepageProperties(Duration.ofSeconds(2)));

		PublicHomepageView view = aggregation.forSite(SITE);
		assertThat(view.modules()).hasSize(12);
		assertThat(peak.get()).isLessThanOrEqualTo(8);
	}

	private static PublicArticleListItem sampleArticle(String slug) {
		return new PublicArticleListItem(slug, "Title", "Summary", "news",
				List.of(), NOW, 0L, "FREE", null);
	}

	private static HomepageLayoutRepository stubRepo(HomepageLayout layout) {
		return new HomepageLayoutRepository() {
			@Override
			public Optional<HomepageLayout> findBySite(Long siteId) {
				return Optional.of(layout);
			}

			@Override
			public HomepageLayout insert(HomepageLayout l) {
				throw new UnsupportedOperationException();
			}

			@Override
			public HomepageLayout revise(HomepageLayout l, long expectedVersion) {
				throw new UnsupportedOperationException();
			}

			@Override
			public void appendChange(Long siteId, List<HomepageModule> before, List<HomepageModule> after,
					long actorId, Instant changedAt) {
				throw new UnsupportedOperationException();
			}
		};
	}

	private static ConfigurationCache noOpCache() {
		return new ConfigurationCache() {
			@Override
			public <T> T read(Region region, Long siteId, Supplier<T> loader) {
				return loader.get();
			}

			@Override
			public void invalidate(Region region, Long siteId) {
			}
		};
	}
}
