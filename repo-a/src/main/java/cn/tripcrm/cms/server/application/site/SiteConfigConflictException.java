package cn.tripcrm.cms.server.application.site;

import cn.tripcrm.cms.server.domain.site.SiteConfigKey;

/**
 * 供 HTTP 层回 409 的冲突：带上对方当前的版本号与最后修改人（用户名），不做 diff。
 * 用户名在这里解析，是因为领域只知道账号 id，而响应要给人看。
 */
public class SiteConfigConflictException extends RuntimeException {

	private final SiteConfigKey key;
	private final long currentVersion;
	private final String lastModifiedBy;

	public SiteConfigConflictException(SiteConfigKey key, long currentVersion, String lastModifiedBy) {
		super("site config '" + key.code() + "' is already at version " + currentVersion);
		this.key = key;
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public SiteConfigKey key() {
		return key;
	}

	public long currentVersion() {
		return currentVersion;
	}

	public String lastModifiedBy() {
		return lastModifiedBy;
	}
}
