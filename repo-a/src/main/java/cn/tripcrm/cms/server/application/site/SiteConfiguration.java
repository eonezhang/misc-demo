package cn.tripcrm.cms.server.application.site;

import cn.tripcrm.cms.server.application.cache.ConfigurationCache;
import cn.tripcrm.cms.server.domain.site.SiteConfigItem;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 读路径的站点配置视图：一次取回本站全部配置项并放进进程内短 TTL 缓存。
 * 写路径仍直接读仓储拿最新版本，写入成功后调用 {@link #invalidate(Long)} 让本站立即失效。
 */
@Component
public class SiteConfiguration {

	private final SiteConfigRepository configs;
	private final ConfigurationCache cache;

	public SiteConfiguration(SiteConfigRepository configs, ConfigurationCache cache) {
		this.configs = configs;
		this.cache = cache;
	}

	public List<SiteConfigItem> itemsOf(Long siteId) {
		return cache.read(ConfigurationCache.Region.SITE_CONFIG, siteId, () -> configs.findAll(siteId));
	}

	public Optional<SiteConfigItem> find(Long siteId, SiteConfigKey key) {
		return itemsOf(siteId).stream().filter(item -> item.key() == key).findFirst();
	}

	public void invalidate(Long siteId) {
		cache.invalidate(ConfigurationCache.Region.SITE_CONFIG, siteId);
	}
}
