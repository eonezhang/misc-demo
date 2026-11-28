package cn.tripcrm.cms.server.site.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.Objects;

/**
 * 一个站点上一项配置的当前状态（spec: SiteConfig 项）。每个键独立持有版本号，
 * 因此两个人改不同键不会互相冲突，改同一个键由 expectedVersion 判定。
 * 未配置的键没有这个对象——"缺失"与"配置成空串"因此可区分。
 * 规范构造器供持久化映射还原；首次写入请使用 {@link #create}。
 */
public record SiteConfigItem(SiteConfigKey key, SiteConfigValue value, long version, long updatedBy,
		Instant updatedAt) {

	public SiteConfigItem {
		Objects.requireNonNull(key, "key");
		Objects.requireNonNull(value, "value");
		Objects.requireNonNull(updatedAt, "updatedAt");
	}

	/** 第一次写入：版本从 1 开始。 */
	public static SiteConfigItem create(SiteConfigKey key, SiteConfigValue value, long updatedBy,
			Instant updatedAt) {
		Objects.requireNonNull(key, "key");
		key.validate(value);
		return new SiteConfigItem(key, value, 1, updatedBy, updatedAt);
	}

	/** 乐观并发：只有 expectedVersion 等于当前版本才允许推进。 */
	public SiteConfigItem revise(SiteConfigValue newValue, long expectedVersion, long editorId,
			Instant editedAt) {
		key.validate(newValue);
		if (expectedVersion != version) {
			throw new BusinessException(SiteErrorCode.CONFIG_VERSION_CONFLICT,
					key.code(), version, updatedBy);
		}
		return new SiteConfigItem(key, newValue, version + 1, editorId, editedAt);
	}
}
