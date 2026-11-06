package cn.tripcrm.cms.server.application.tag;

/** 供 HTTP 层回 409 的冲突：带上对方当前的版本号与最后修改人（用户名），不做 diff。 */
public class TagConflictException extends RuntimeException {

	private final Long tagId;
	private final long currentVersion;
	private final String lastModifiedBy;

	public TagConflictException(Long tagId, long currentVersion, String lastModifiedBy) {
		super("tag " + tagId + " is already at version " + currentVersion);
		this.tagId = tagId;
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public Long tagId() {
		return tagId;
	}

	public long currentVersion() {
		return currentVersion;
	}

	public String lastModifiedBy() {
		return lastModifiedBy;
	}
}
