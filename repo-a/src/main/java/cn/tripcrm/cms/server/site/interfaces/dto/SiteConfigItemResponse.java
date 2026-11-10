package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** 后台视角的一项配置：当前值、是否配置过、以及下次写入要携带的版本号。 */
@Schema(description = "单个配置项明细响应")
public record SiteConfigItemResponse(
		@Schema(description = "配置项标识键", example = "site_name")
		String key,
		@Schema(description = "配置项当前值")
		Object value,
		@Schema(description = "是否已配置", example = "true")
		boolean configured,
		@Schema(description = "当前版本号（乐观锁，修改时需作为 expectedVersion 提交）", example = "1")
		long version,
		@Schema(description = "最后更新时间 (UTC)")
		Instant updatedAt) {

	public static SiteConfigItemResponse of(SiteConfigKey key, SiteConfigItem item) {
		return new SiteConfigItemResponse(key.code(), SiteConfigValueView.render(item.value()), true,
				item.version(), item.updatedAt());
	}

	public static SiteConfigItemResponse unconfigured(SiteConfigKey key) {
		return new SiteConfigItemResponse(key.code(), SiteConfigValueView.absent(key), false, 0, null);
	}
}
