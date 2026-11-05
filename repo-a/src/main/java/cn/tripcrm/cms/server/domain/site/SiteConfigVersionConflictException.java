package cn.tripcrm.cms.server.domain.site;

/** 配置项已被别人改过：对方版本号与最后修改人由 HTTP 层回给调用方（不做 diff）。 */
public class SiteConfigVersionConflictException extends RuntimeException {

	private final SiteConfigKey key;
	private final long expectedVersion;
	private final long currentVersion;
	private final Long lastModifiedBy;

	public SiteConfigVersionConflictException(SiteConfigKey key, long expectedVersion, long currentVersion,
			Long lastModifiedBy) {
		super("site config '" + key.code() + "' is at version " + currentVersion
				+ ", not the expected " + expectedVersion);
		this.key = key;
		this.expectedVersion = expectedVersion;
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public SiteConfigKey key() {
		return key;
	}

	public long expectedVersion() {
		return expectedVersion;
	}

	public long currentVersion() {
		return currentVersion;
	}

	/** 最后修改人的后台账号 id；首次写入尚无修改人时为 null。 */
	public Long lastModifiedBy() {
		return lastModifiedBy;
	}
}
