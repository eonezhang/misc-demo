package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.search.application.SearchSubmissionRecorder;
import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.site.application.SiteConfiguration;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
class ArticleSearchSubmissionRecorder {

	private static final String SOURCE_TYPE = "ARTICLE";

	private final SiteConfiguration siteConfiguration;
	private final SearchSubmissionRecorder submissions;

	ArticleSearchSubmissionRecorder(SiteConfiguration siteConfiguration, SearchSubmissionRecorder submissions) {
		this.siteConfiguration = siteConfiguration;
		this.submissions = submissions;
	}

	void published(Site site, Article article) {
		record(site, article, SearchChangeType.UPSERT, article.publishedAt());
	}

	void removed(Site site, Article article, Instant removedAt) {
		record(site, article, SearchChangeType.REMOVE, removedAt);
	}

	private void record(Site site, Article article, SearchChangeType changeType, Instant occurredAt) {
		SiteConfigItem config = siteConfiguration.find(site.id(), SiteConfigKey.SITE_PUBLIC_BASE_URL)
				.orElse(null);
		if (config == null || !(config.value() instanceof SiteConfigValue.Text baseUrl)) {
			return;
		}
		String slug = article.slug();
		if (slug == null || slug.isBlank()) {
			return;
		}
		submissions.record(new SearchSubmissionIntent(
				site.id(), site.siteCode(), SOURCE_TYPE, article.id(), changeType,
				baseUrl.value() + "/articles/" + slug, article.version(), occurredAt));
	}
}
