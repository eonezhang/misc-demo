package cn.tripcrm.cms.server.application.column;

/**
 * 供 HTTP 层回 409 的冲突：带上对方当前的版本号与最后修改人（用户名），不做 diff。
 * 用户名在这里解析，是因为领域只知道账号 id，而响应要给人看。
 */
public class ColumnConflictException extends RuntimeException {

	private final Long columnId;
	private final long currentVersion;
	private final String lastModifiedBy;

	public ColumnConflictException(Long columnId, long currentVersion, String lastModifiedBy) {
		super("column " + columnId + " is already at version " + currentVersion);
		this.columnId = columnId;
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public Long columnId() {
		return columnId;
	}

	public long currentVersion() {
		return currentVersion;
	}

	public String lastModifiedBy() {
		return lastModifiedBy;
	}
}
