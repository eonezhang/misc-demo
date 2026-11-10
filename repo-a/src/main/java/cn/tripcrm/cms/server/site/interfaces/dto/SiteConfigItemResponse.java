package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;

import java.time.Instant;

/** 后台视角的一项配置：当前值、是否配置过、以及下次写入要携带的版本号。 */
public record SiteConfigItemResponse(String key, Object value, boolean configured, long version,
		Instant updatedAt) {

	public static SiteConfigItemResponse of(SiteConfigKey key, SiteConfigItem item) {
		return new SiteConfigItemResponse(key.code(), SiteConfigValueView.render(item.value()), true,
				item.version(), item.updatedAt());
	}

	public static SiteConfigItemResponse unconfigured(SiteConfigKey key) {
		return new SiteConfigItemResponse(key.code(), SiteConfigValueView.absent(key), false, 0, null);
	}
}
