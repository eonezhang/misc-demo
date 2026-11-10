package cn.tripcrm.cms.server.domain.site;

public abstract sealed class SiteDomainException extends RuntimeException
		permits SiteDomainException.InvalidData,
				SiteDomainException.AlreadyExists,
				SiteDomainException.InvalidConfigValue,
				SiteDomainException.ConfigVersionConflict {

	protected SiteDomainException(String message) {
		super(message);
	}

	/** 站点自身的不变式被破坏：建站必须同时给出标识与名称。 */
	public static final class InvalidData extends SiteDomainException {
		public InvalidData(String message) {
			super(message);
		}
	}

	/** siteCode 全局唯一，重复建站被拒（ADR-0001）。 */
	public static final class AlreadyExists extends SiteDomainException {
		private final String siteCode;

		public AlreadyExists(String siteCode) {
			super("a site with this siteCode already exists: " + siteCode);
			this.siteCode = siteCode;
		}

		public String siteCode() {
			return siteCode;
		}
	}

	/** 保存的配置值违反该键自身的规则；字段级问题码随异常一起交给 HTTP 层。 */
	public static final class InvalidConfigValue extends SiteDomainException {
		private final SiteConfigKey key;
		private final SiteConfigProblem problem;

		public InvalidConfigValue(SiteConfigKey key, SiteConfigProblem problem) {
			super("site config '" + key.code() + "' rejected: " + problem);
			this.key = key;
			this.problem = problem;
		}

		public SiteConfigKey key() {
			return key;
		}

		public SiteConfigProblem problem() {
			return problem;
		}
	}

	/** 配置项已被别人改过：对方版本号与最后修改人由 HTTP 层回给调用方（不做 diff）。 */
	public static final class ConfigVersionConflict extends SiteDomainException {
		private final SiteConfigKey key;
		private final long expectedVersion;
		private final long currentVersion;
		private final Long lastModifiedBy;

		public ConfigVersionConflict(SiteConfigKey key, long expectedVersion, long currentVersion,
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

		public Long lastModifiedBy() {
			return lastModifiedBy;
		}
	}
}
