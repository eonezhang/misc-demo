package cn.tripcrm.cms.server.application.homepage;

/** 首页版式的 409：带上当前版本与最后修改人，前端可以提示"别人改过"而不是只报失败。 */
public class HomepageConflictException extends RuntimeException {

	private final long currentVersion;
	private final String lastModifiedBy;

	public HomepageConflictException(long currentVersion, String lastModifiedBy) {
		super("homepage layout was changed by someone else");
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public long currentVersion() {
		return currentVersion;
	}

	public String lastModifiedBy() {
		return lastModifiedBy;
	}
}
