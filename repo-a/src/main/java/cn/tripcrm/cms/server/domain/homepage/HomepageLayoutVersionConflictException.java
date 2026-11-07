package cn.tripcrm.cms.server.domain.homepage;

/** 版式已被别人改过：调用方携带的 expectedVersion 落后于库里版本。 */
public class HomepageLayoutVersionConflictException extends RuntimeException {

	private final long expectedVersion;
	private final long currentVersion;
	private final Long lastModifiedBy;

	public HomepageLayoutVersionConflictException(long expectedVersion, long currentVersion,
			Long lastModifiedBy) {
		super("homepage layout version conflict: expected " + expectedVersion + " but was "
				+ currentVersion);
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

	public Long lastModifiedBy() {
		return lastModifiedBy;
	}
}
