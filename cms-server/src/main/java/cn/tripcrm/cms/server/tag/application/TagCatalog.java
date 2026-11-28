package cn.tripcrm.cms.server.tag.application;

import cn.tripcrm.cms.server.common.cache.ConfigurationCache;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.tag.domain.Tag;
import cn.tripcrm.cms.server.tag.domain.TagName;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 前台按标签标识（归一化名称）定位标签时用的短 TTL 词表视图。
 * 词表是"读多写少"的配置类数据，因此整体按站点缓存；任何标签写入（新建、改名、合并、
 * 停用、删除）都会让本站词表立即失效，单实例内改名依旧即时反映。
 */
@Component
public class TagCatalog {

	private final TagRepository tags;
	private final ConfigurationCache cache;

	public TagCatalog(TagRepository tags, ConfigurationCache cache) {
		this.tags = tags;
		this.cache = cache;
	}

	public List<Tag> findAll(Site site) {
		return cache.read(ConfigurationCache.Region.TAG_CATALOG, site.id(),
				() -> tags.findAllBySite(site.id()));
	}

	public Optional<Tag> findByNormalizedName(Site site, String name) {
		String normalized = TagName.of(name).normalized();
		return findAll(site).stream()
				.filter(tag -> tag.normalizedName().equals(normalized))
				.findFirst();
	}

	public void invalidate(Long siteId) {
		cache.invalidate(ConfigurationCache.Region.TAG_CATALOG, siteId);
	}
}
