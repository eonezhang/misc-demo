package cn.tripcrm.cms.server.site.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 一个站点上一项配置的当前状态（spec: SiteConfig 项）。每个键独立持有版本号，
 * 因此两个人改不同键不会互相冲突，改同一个键由 expectedVersion 判定。
 * 未配置的键没有这个对象——"缺失"与"配置成空串"因此可区分。
 */
public final class SiteConfigItem {

	private final SiteConfigKey key;
	private final SiteConfigValue value;
	private final long version;
	private final long updatedBy;
	private final Instant updatedAt;

	private SiteConfigItem(SiteConfigKey key, SiteConfigValue value, long version, long updatedBy,
			Instant updatedAt) {
		this.key = key;
		this.value = value;
		this.version = version;
		this.updatedBy = updatedBy;
		this.updatedAt = updatedAt;
	}

	/** 第一次写入：版本从 1 开始。 */
	public static SiteConfigItem create(SiteConfigKey key, SiteConfigValue value, long updatedBy,
			Instant updatedAt) {
		Objects.requireNonNull(key, "key");
		key.validate(value);
		return new SiteConfigItem(key, value, 1, updatedBy, Objects.requireNonNull(updatedAt, "updatedAt"));
	}

	/** 从存储里还原。 */
	public static SiteConfigItem stored(SiteConfigKey key, SiteConfigValue value, long version, long updatedBy,
			Instant updatedAt) {
		return new SiteConfigItem(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"),
				version, updatedBy, Objects.requireNonNull(updatedAt, "updatedAt"));
	}

	/** 乐观并发：只有 expectedVersion 等于当前版本才允许推进。 */
	public SiteConfigItem revise(SiteConfigValue newValue, long expectedVersion, long editorId,
			Instant editedAt) {
		key.validate(newValue);
		if (expectedVersion != version) {
			throw new SiteDomainException.ConfigVersionConflict(key, expectedVersion, version, updatedBy);
		}
		return new SiteConfigItem(key, newValue, version + 1, editorId,
				Objects.requireNonNull(editedAt, "editedAt"));
	}

	public SiteConfigKey key() {
		return key;
	}

	public SiteConfigValue value() {
		return value;
	}

	public long version() {
		return version;
	}

	public long updatedBy() {
		return updatedBy;
	}

	public Instant updatedAt() {
		return updatedAt;
	}
}
