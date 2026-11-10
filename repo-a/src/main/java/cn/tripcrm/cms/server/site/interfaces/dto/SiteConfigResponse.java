package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 后台读配置：十二个键一个不少，未配置的也在列表里（version 0）。 */
@Schema(description = "后台站点配置完整列表响应")
public record SiteConfigResponse(
		@Schema(description = "站点标识码", example = "tech-blog")
		String siteCode,
		@Schema(description = "全部十二项配置项列表")
		List<SiteConfigItemResponse> items) {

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
