package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import cn.tripcrm.cms.server.domain.site.SiteConfigItem;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 后台读配置：十二个键一个不少，未配置的也在列表里（version 0）。 */
public record SiteConfigResponse(String siteCode, List<SiteConfigItemResponse> items) {

	public static SiteConfigResponse of(String siteCode, List<SiteConfigItem> configured) {
		Map<SiteConfigKey, SiteConfigItem> byKey = configured.stream()
				.collect(Collectors.toMap(SiteConfigItem::key, Function.identity()));
		List<SiteConfigItemResponse> items = Arrays.stream(SiteConfigKey.values())
				.map(key -> byKey.containsKey(key)
						? SiteConfigItemResponse.of(key, byKey.get(key))
						: SiteConfigItemResponse.unconfigured(key))
				.toList();
		return new SiteConfigResponse(siteCode, items);
	}
}
