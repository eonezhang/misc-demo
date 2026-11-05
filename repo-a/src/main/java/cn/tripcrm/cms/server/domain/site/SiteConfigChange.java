package cn.tripcrm.cms.server.domain.site;

import java.time.Instant;
import java.util.Objects;

/**
 * 一次配置变更的留痕：键、旧值、新值、操作人、时间。只增不改——
 * 仓储端口只有 append 与查询，没有 update/delete，HTTP 层也没有对应动作。
 */
public record SiteConfigChange(SiteConfigKey key, SiteConfigValue oldValue, SiteConfigValue newValue,
		long changedBy, Instant changedAt) {

	public SiteConfigChange {
		Objects.requireNonNull(key, "key");
		Objects.requireNonNull(newValue, "newValue");
		Objects.requireNonNull(changedAt, "changedAt");
	}
}
