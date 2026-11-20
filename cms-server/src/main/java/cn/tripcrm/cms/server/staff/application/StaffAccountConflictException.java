package cn.tripcrm.cms.server.staff.application;

/** 账号被他人先改过：响应需要对方的版本号与最后修改人用户名。 */
public class StaffAccountConflictException extends RuntimeException {

	private final long currentVersion;
	private final String lastModifiedBy;

	public StaffAccountConflictException(long currentVersion, String lastModifiedBy) {
		super("the staff account is at version " + currentVersion);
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
