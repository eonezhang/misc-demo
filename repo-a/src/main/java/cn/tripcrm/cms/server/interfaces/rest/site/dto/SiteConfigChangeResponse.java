package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import cn.tripcrm.cms.server.application.site.SiteConfigChangeView;

import java.time.Instant;

/** 一条配置留痕：键、旧值、新值、操作人、时间。 */
public record SiteConfigChangeResponse(String key, Object oldValue, Object newValue, String changedBy,
		Instant changedAt) {

	public static SiteConfigChangeResponse of(SiteConfigChangeView change) {
		return new SiteConfigChangeResponse(change.key().code(),
				change.oldValue() == null ? null : SiteConfigValueView.render(change.oldValue()),
				SiteConfigValueView.render(change.newValue()), change.changedBy(), change.changedAt());
	}
}
