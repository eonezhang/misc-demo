package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.SummaryLimit;
import cn.tripcrm.cms.server.article.domain.TagLimit;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import cn.tripcrm.cms.server.site.application.SiteConfiguration;
import org.springframework.stereotype.Component;

/**
 * 文章写路径读站点配置的那几项：摘要上限、每篇标签上限、SEO 兜底用的站名。
 * 缺失时按默认值回落（ADR-0008：默认值是消费方的有效值语义，不在建站时物化）。
 */
@Component
public class SiteArticlePolicies {

	private static final int DEFAULT_SUMMARY_MAX_LENGTH = 500;
	private static final int DEFAULT_MAX_TAGS_PER_ARTICLE = 10;

	private final SiteConfiguration configs;

	public SiteArticlePolicies(SiteConfiguration configs) {
		this.configs = configs;
	}

	public SummaryLimit summaryLimit(Site site) {
		return new SummaryLimit(summaryMaxLength(site));
	}

	public TagLimit tagLimit(Site site) {
		return new TagLimit(maxTagsPerArticle(site));
	}

	public int summaryMaxLength(Site site) {
		return intConfig(site, SiteConfigKey.SUMMARY_MAX_LENGTH, DEFAULT_SUMMARY_MAX_LENGTH);
	}

	public int maxTagsPerArticle(Site site) {
		return intConfig(site, SiteConfigKey.MAX_TAGS_PER_ARTICLE, DEFAULT_MAX_TAGS_PER_ARTICLE);
	}

	private int intConfig(Site site, SiteConfigKey key, int fallback) {
		return configs.find(site.id(), key)
				.map(item -> ((SiteConfigValue.WholeNumber) item.value()).value())
				.orElse(fallback);
	}

	/** SEO 兜底用的站名：优先站点配置，未配置时回落到站点自身名称。 */
	public String siteName(Site site) {
		return configs.find(site.id(), SiteConfigKey.SITE_NAME)
				.map(item -> ((SiteConfigValue.Text) item.value()).value())
				.filter(name -> !name.isBlank())
				.orElse(site.name());
	}
}
