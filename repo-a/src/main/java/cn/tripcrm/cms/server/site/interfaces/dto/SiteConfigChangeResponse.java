package cn.tripcrm.cms.server.site.interfaces.dto;

import cn.tripcrm.cms.server.site.application.SiteConfigChangeView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** 一条配置留痕：键、旧值、新值、操作人、时间。 */
@Schema(description = "站点配置变更审计留痕记录")
public record SiteConfigChangeResponse(
		@Schema(description = "变更的配置项标识键", example = "site_name")
		String key,
		@Schema(description = "变更前旧值")
		Object oldValue,
		@Schema(description = "变更后新值")
		Object newValue,
		@Schema(description = "操作人账号", example = "admin")
		String changedBy,
		@Schema(description = "变更发生时间 (UTC)")
		Instant changedAt) {

	public static SiteConfigChangeResponse of(SiteConfigChangeView change) {
		return new SiteConfigChangeResponse(change.key().code(),
				change.oldValue() == null ? null : SiteConfigValueView.render(change.oldValue()),
				SiteConfigValueView.render(change.newValue()), change.changedBy(), change.changedAt());
	}
}
