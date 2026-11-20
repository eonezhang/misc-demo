package cn.tripcrm.cms.server.homepage.domain;

public abstract sealed class HomepageDomainException extends RuntimeException
		permits HomepageDomainException.VersionConflict, HomepageDomainException.InvalidLayout {

	protected HomepageDomainException(String message) {
		super(message);
	}

	/** 版式已被别人改过：调用方携带的 expectedVersion 落后于库里版本。 */
	public static final class VersionConflict extends HomepageDomainException {
		private final long expectedVersion;
		private final long currentVersion;
		private final Long lastModifiedBy;

		public VersionConflict(long expectedVersion, long currentVersion, Long lastModifiedBy) {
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

	/** 首页版式或某个模块违反自身规则；field 与 code 供接口层组成字段级错误体。 */
	public static final class InvalidLayout extends HomepageDomainException {
		private final String field;
		private final String code;

		public InvalidLayout(String field, String code) {
			super(field + " is invalid: " + code);
			this.field = field;
			this.code = code;
		}

		public String field() {
			return field;
		}

		public String code() {
			return code;
		}
	}
}
