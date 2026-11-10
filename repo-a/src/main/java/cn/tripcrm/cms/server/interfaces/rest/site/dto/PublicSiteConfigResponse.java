package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import cn.tripcrm.cms.server.domain.site.SiteConfigItem;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 公开读配置：values 给十二个键的当前值（缺失为 null，集合键为 []），
 * configured 给出"是否已配置"，供前台决定 canonical 与 og:url 是否输出。
 * 两个映射都含全部十二个键，形状稳定，前端不用按缺失分支处理。
 */
public record PublicSiteConfigResponse(String siteCode, Map<String, Object> values,
		Map<String, Boolean> configured) {

	public static PublicSiteConfigResponse of(String siteCode, List<SiteConfigItem> configuredItems) {
		Map<SiteConfigKey, SiteConfigItem> byKey = configuredItems.stream()
				.collect(Collectors.toMap(SiteConfigItem::key, Function.identity()));
		Map<String, Object> values = new LinkedHashMap<>();
		Map<String, Boolean> configured = new LinkedHashMap<>();
		Arrays.stream(SiteConfigKey.values()).forEach(key -> {
			SiteConfigItem item = byKey.get(key);
			configured.put(key.code(), item != null);
			values.put(key.code(),
					item == null ? SiteConfigValueView.absent(key) : SiteConfigValueView.render(item.value()));
		});
		return new PublicSiteConfigResponse(siteCode, values, configured);
	}
}
