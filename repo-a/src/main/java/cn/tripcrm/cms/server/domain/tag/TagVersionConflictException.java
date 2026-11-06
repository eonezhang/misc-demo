package cn.tripcrm.cms.server.domain.tag;

/** 标签已被别人改过：对方版本号与最后修改人由 HTTP 层回给调用方（不做 diff）。 */
public class TagVersionConflictException extends RuntimeException {

	private final long expectedVersion;
	private final long currentVersion;
	private final Long lastModifiedBy;

	public TagVersionConflictException(long expectedVersion, long currentVersion, Long lastModifiedBy) {
		super("tag is at version " + currentVersion + ", not the expected " + expectedVersion);
		this.expectedVersion = expectedVersion;
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public long expectedVersion() {
		return expectedVersion;
	}

	public long currentVersion() {
		return currentVersion;
	}

	/** 最后修改人的后台账号 id；可据此查出用户名回给前端。 */
	public Long lastModifiedBy() {
		return lastModifiedBy;
	}
}
